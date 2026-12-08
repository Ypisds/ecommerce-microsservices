package com.ypisds.ecommerce_microsservices.produto_service.Service;

import java.io.IOException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.github.slugify.Slugify;
import com.ypisds.ecommerce_microsservices.produto_service.Dto.Request.ProdutoPostRequestDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Dto.Request.ProdutoPutRequestDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Dto.Response.ProdutoResponseDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Exception.Exceptions.CategoriaNaoEncontradaException;
import com.ypisds.ecommerce_microsservices.produto_service.Exception.Exceptions.ProdutoNaoEncontradoException;
import com.ypisds.ecommerce_microsservices.produto_service.Mapper.ProdutoMapper;
import com.ypisds.ecommerce_microsservices.produto_service.Model.Categoria;
import com.ypisds.ecommerce_microsservices.produto_service.Model.Produto;
import com.ypisds.ecommerce_microsservices.produto_service.Model.ProdutoFoto;
import com.ypisds.ecommerce_microsservices.produto_service.Repository.CategoriaRepository;
import com.ypisds.ecommerce_microsservices.produto_service.Repository.ProdutoRepository;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@RequiredArgsConstructor
@Slf4j 
public class ProdutoService {
    
    private final ProdutoRepository produtoRepository;
    private final ProdutoFotoService produtoFotoService;
    private final CategoriaRepository categoriaRepository;
    private final Slugify slugify;
    private final ProdutoMapper produtoMapper;

    @Transactional(rollbackFor = Exception.class)
    public ProdutoResponseDTO salvarProduto(ProdutoPostRequestDTO produtoPostRequestDTO, MultipartFile file) throws IOException {
        Produto produto = produtoMapper.toEntity(produtoPostRequestDTO);
        Categoria categoria = categoriaRepository.findById(produtoPostRequestDTO.categoriaId())
                            .orElseThrow(() -> new CategoriaNaoEncontradaException("Categoria não encontrada"));
        produto.setCategoria(categoria);
        produto.setSlug("temporario");

        produto = produtoRepository.save(produto);
        produto.setSlug(
            slugify.slugify(produto.getNome() + " " + produto.getId())
        );

        // Salvando a foto
        ProdutoFoto produtoFoto = produtoFotoService.uploadFoto(file, produto);

        produto = produtoRepository.save(produto);

        produto.getFotos().add(produtoFoto);

        return produtoMapper.toResponseDTO(produto);
    }

    @Transactional(readOnly = true)
    public ProdutoResponseDTO buscarPorId(Long id) {
        Produto produto = buscarProdutoOuFalhar(id);
        return produtoMapper.toResponseDTO(produto);
    }

    @Transactional(readOnly = true)
    public ProdutoResponseDTO buscarPorSlug(String slug) {
        Produto produto = produtoRepository.findBySlug(slug)
                .orElseThrow(() -> new ProdutoNaoEncontradoException("Produto não encontrado com o slug: " + slug));
        return produtoMapper.toResponseDTO(produto);
    }

    @Transactional(readOnly = true)
    public Page<ProdutoResponseDTO> listarProdutos(String nome, Pageable pageable) {
        Page<Produto> paginaProdutos;

        if (nome != null && !nome.isBlank()) {
            paginaProdutos = produtoRepository.encontrarProdutosPorNome(nome, pageable);
        } else {
            paginaProdutos = produtoRepository.findAll(pageable);
        }

        return paginaProdutos.map(produtoMapper::toResponseDTO);
    }

    @Transactional(rollbackFor = Exception.class)
    public ProdutoResponseDTO atualizarProduto(Long id, ProdutoPutRequestDTO dto) {
        Produto produto = buscarProdutoOuFalhar(id);

        if (dto.categoriaId() != null && !dto.categoriaId().equals(produto.getCategoria().getId())) {
            Categoria novaCategoria = buscarCategoriaOuFalhar(dto.categoriaId());
            produto.setCategoria(novaCategoria);
        }

        // Atualiza campos básicos via MapStruct (@MappingTarget)
        produtoMapper.updateEntityFromDto(dto, produto);

        // Atualiza o slug com o novo nome mantendo o ID original
        produto.setSlug(slugify.slugify(produto.getNome() + " " + produto.getId()));

        produto = produtoRepository.save(produto);
        return produtoMapper.toResponseDTO(produto);
    }

    // DELETE
    @Transactional(rollbackFor = Exception.class)
    public void deletarProduto(Long id) {
        Produto produto = buscarProdutoOuFalhar(id);

        // Remove os arquivos físicos no MinIO antes de apagar do banco
        if (produto.getFotos() != null && !produto.getFotos().isEmpty()) {
            produto.getFotos().forEach(foto -> {
                try {
                    produtoFotoService.deletarFoto(foto);
                } catch (Exception e) {
                    log.error("Erro ao remover foto {} do storage para o produto {}", foto.getId(), id, e);
                }
            });
        }

        produtoRepository.delete(produto);
    }

    // MÉTODOS AUXILIARES PRIVADOS
    private Produto buscarProdutoOuFalhar(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new ProdutoNaoEncontradoException("Produto não encontrado com ID: " + id));
    }

    private Categoria buscarCategoriaOuFalhar(Long categoriaId) {
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new CategoriaNaoEncontradaException("Categoria não encontrada com ID: " + categoriaId));
    }

}
