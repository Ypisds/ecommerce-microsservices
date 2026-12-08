package com.ypisds.ecommerce_microsservices.produto_service.Controller;

import java.io.IOException;
import java.net.URI;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.ypisds.ecommerce_microsservices.produto_service.Dto.Request.ProdutoPostRequestDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Dto.Request.ProdutoPutRequestDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Dto.Response.ProdutoResponseDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Service.ProdutoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
@Tag(name = "Produtos", description = "Gerenciamento do catálogo de produtos")
public class ProdutoController {

    private final ProdutoService produtoService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "Cadastrar novo produto",
        description = "Cria um produto no catálogo e realiza o upload da foto principal para o MinIO."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Produto criado com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos ou arquivo ausente", content = @Content),
        @ApiResponse(responseCode = "404", description = "Categoria não encontrada", content = @Content)
    })
    public ResponseEntity<ProdutoResponseDTO> criar(
            @Parameter(
                description = "Dados do produto em formato JSON",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
            )
            @RequestPart("produto") @Valid ProdutoPostRequestDTO dto,
            
            @Parameter(description = "Arquivo de imagem do produto")
            @RequestPart("file") MultipartFile file) throws IOException {

        ProdutoResponseDTO response = produtoService.salvarProduto(dto, file);
        
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar produto por ID", description = "Retorna os detalhes de um produto específico pelo seu identificador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produto encontrado"),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado", content = @Content)
    })
    public ResponseEntity<ProdutoResponseDTO> buscarPorId(
            @Parameter(description = "ID do produto", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(produtoService.buscarPorId(id));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Buscar produto por Slug", description = "Retorna os detalhes de um produto a partir da sua URL amigável (slug).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produto encontrado"),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado", content = @Content)
    })
    public ResponseEntity<ProdutoResponseDTO> buscarPorSlug(
            @Parameter(description = "Slug único do produto", example = "teclado-mecanico-1") @PathVariable String slug) {
        return ResponseEntity.ok(produtoService.buscarPorSlug(slug));
    }

    @GetMapping
    @Operation(
        summary = "Listar produtos paginados",
        description = "Retorna uma página de produtos com suporte a filtro opcional por nome, paginação e ordenação."
    )
    @ApiResponse(responseCode = "200", description = "Página de produtos retornada com sucesso")
    public ResponseEntity<Page<ProdutoResponseDTO>> listar(
            @Parameter(description = "Filtro parcial pelo nome do produto (case-insensitive)", example = "Teclado")
            @RequestParam(required = false) String nome,
            
            @ParameterObject
            @PageableDefault(page = 0, size = 12, sort = "nome", direction = Sort.Direction.ASC) Pageable pageable) {
        
        return ResponseEntity.ok(produtoService.listarProdutos(nome, pageable));
    }

    @PutMapping("/{id}")
    @Operation(
        summary = "Atualizar dados do produto",
        description = "Atualiza os atributos básicos, categoria e regenera o slug do produto. Fotos são gerenciadas em endpoint próprio."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produto atualizado com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados de entrada inválidos", content = @Content),
        @ApiResponse(responseCode = "404", description = "Produto ou categoria não encontrados", content = @Content)
    })
    public ResponseEntity<ProdutoResponseDTO> atualizar(
            @Parameter(description = "ID do produto", example = "1") @PathVariable Long id,
            @RequestBody @Valid ProdutoPutRequestDTO dto) {
        
        return ResponseEntity.ok(produtoService.atualizarProduto(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(
        summary = "Excluir produto",
        description = "Remove o produto do banco de dados e exclui os arquivos associados no MinIO."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Produto excluído com sucesso"),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado", content = @Content)
    })
    public ResponseEntity<Void> deletar(
            @Parameter(description = "ID do produto", example = "1") @PathVariable Long id) {
        
        produtoService.deletarProduto(id);
        return ResponseEntity.noContent().build();
    }
}