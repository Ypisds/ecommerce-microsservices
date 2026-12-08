package com.ypisds.ecommerce_microsservices.produto_service.Controller;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ypisds.ecommerce_microsservices.produto_service.Dto.Request.ProdutoPostRequestDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Dto.Request.ProdutoPutRequestDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Dto.Response.ProdutoResponseDTO;
import com.ypisds.ecommerce_microsservices.produto_service.Exception.Exceptions.CategoriaNaoEncontradaException;
import com.ypisds.ecommerce_microsservices.produto_service.Exception.Exceptions.ProdutoNaoEncontradoException;
import com.ypisds.ecommerce_microsservices.produto_service.Service.ProdutoService;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @MockitoBean
    private ProdutoService produtoService;

    // =========================================================================
    // TESTES DE CRIAÇÃO (POST /produtos - MULTIPART)
    // =========================================================================

    @Test
    void deveCriarProdutoComSucesso() throws Exception {
        ProdutoPostRequestDTO dto = new ProdutoPostRequestDTO(
            "Teclado Mecânico", "Switch Brown", new BigDecimal("350.00"), 1L
        );
        ProdutoResponseDTO response = Mockito.mock(ProdutoResponseDTO.class);
        Mockito.when(response.id()).thenReturn(1L);

        MockMultipartFile produtoPart = new MockMultipartFile(
            "produto",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            objectMapper.writeValueAsBytes(dto)
        );
        MockMultipartFile filePart = new MockMultipartFile(
            "file",
            "teclado.png",
            MediaType.IMAGE_PNG_VALUE,
            "conteudo-imagem".getBytes()
        );

        Mockito.when(produtoService.salvarProduto(eq(dto), any())).thenReturn(response);

        mockMvc.perform(multipart("/produtos")
            .file(produtoPart)
            .file(filePart)
        )
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost/produtos/1"))
        .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void deveRetornarNotFoundAoCriarProdutoComCategoriaInexistente() throws Exception {
        ProdutoPostRequestDTO dto = new ProdutoPostRequestDTO(
            "Teclado Mecânico", "Switch Brown", new BigDecimal("350.00"), 99L
        );

        MockMultipartFile produtoPart = new MockMultipartFile(
            "produto",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            objectMapper.writeValueAsBytes(dto)
        );
        MockMultipartFile filePart = new MockMultipartFile(
            "file",
            "teclado.png",
            MediaType.IMAGE_PNG_VALUE,
            "conteudo-imagem".getBytes()
        );

        Mockito.when(produtoService.salvarProduto(eq(dto), any()))
            .thenThrow(new CategoriaNaoEncontradaException("Categoria não encontrada"));

        mockMvc.perform(multipart("/produtos")
            .file(produtoPart)
            .file(filePart)
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.detail").value("Categoria não encontrada"))
        .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void deveRetornarBadRequestQuandoPayloadDeCriacaoForInvalido() throws Exception {
        ProdutoPostRequestDTO dtoInvalido = new ProdutoPostRequestDTO(
            "", "", null, null
        );

        MockMultipartFile produtoPart = new MockMultipartFile(
            "produto",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            objectMapper.writeValueAsBytes(dtoInvalido)
        );
        MockMultipartFile filePart = new MockMultipartFile(
            "file",
            "teclado.png",
            MediaType.IMAGE_PNG_VALUE,
            "conteudo-imagem".getBytes()
        );

        mockMvc.perform(multipart("/produtos")
            .file(produtoPart)
            .file(filePart)
        )
        .andExpect(status().isBadRequest());

        Mockito.verifyNoInteractions(produtoService);
    }

    @Test
    void deveRetornarBadRequestQuandoArquivoNaoForEnviadoNaCriacao() throws Exception {
        ProdutoPostRequestDTO dto = new ProdutoPostRequestDTO(
            "Teclado Mecânico", "Switch Brown", new BigDecimal("350.00"), 1L
        );

        MockMultipartFile produtoPart = new MockMultipartFile(
            "produto",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            objectMapper.writeValueAsBytes(dto)
        );

        mockMvc.perform(multipart("/produtos")
            .file(produtoPart)
        )
        .andExpect(status().isBadRequest());

        Mockito.verifyNoInteractions(produtoService);
    }

    // =========================================================================
    // TESTES DE BUSCA POR ID E SLUG (GET /produtos/{id} e GET /produtos/slug/{slug})
    // =========================================================================

    @Test
    void deveRetornarProdutoPorIdComSucesso() throws Exception {
        ProdutoResponseDTO response = Mockito.mock(ProdutoResponseDTO.class);
        Mockito.when(response.id()).thenReturn(1L);

        Mockito.when(produtoService.buscarPorId(1L)).thenReturn(response);

        mockMvc.perform(get("/produtos/{id}", 1L)
            .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void deveRetornarNotFoundQuandoProdutoPorIdNaoExistir() throws Exception {
        Mockito.when(produtoService.buscarPorId(99L))
            .thenThrow(new ProdutoNaoEncontradoException("Produto não encontrado com ID: 99"));

        mockMvc.perform(get("/produtos/{id}", 99L)
            .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.title").value("Produto não encontrado"))
        .andExpect(jsonPath("$.detail").value("Produto não encontrado com ID: 99"))
        .andExpect(jsonPath("$.type").value("https://api.ecommerce.com/errors/not-found"))
        .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void deveRetornarProdutoPorSlugComSucesso() throws Exception {
        String slug = "teclado-mecanico-1";
        ProdutoResponseDTO response = Mockito.mock(ProdutoResponseDTO.class);
        Mockito.when(response.id()).thenReturn(1L);

        Mockito.when(produtoService.buscarPorSlug(slug)).thenReturn(response);

        mockMvc.perform(get("/produtos/slug/{slug}", slug)
            .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void deveRetornarNotFoundQuandoProdutoPorSlugNaoExistir() throws Exception {
        String slug = "slug-inexistente";

        Mockito.when(produtoService.buscarPorSlug(slug))
            .thenThrow(new ProdutoNaoEncontradoException("Produto não encontrado com o slug: " + slug));

        mockMvc.perform(get("/produtos/slug/{slug}", slug)
            .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.title").value("Produto não encontrado"))
        .andExpect(jsonPath("$.detail").value("Produto não encontrado com o slug: " + slug))
        .andExpect(jsonPath("$.timestamp").exists());
    }

    // =========================================================================
    // TESTES DE LISTAGEM PAGINADA (GET /produtos)
    // =========================================================================

    @Test
    void deveListarProdutosPaginadosSemFiltroComSucesso() throws Exception {
        ProdutoResponseDTO item = Mockito.mock(ProdutoResponseDTO.class);
        Mockito.when(item.id()).thenReturn(1L);
        Page<ProdutoResponseDTO> pagina = new PageImpl<>(List.of(item), PageRequest.of(0, 12), 1);

        Mockito.when(produtoService.listarProdutos(isNull(), any(Pageable.class))).thenReturn(pagina);

        mockMvc.perform(get("/produtos")
            .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].id").value(1L));
    }

    @Test
    void deveListarProdutosFiltrandoPorNomeComSucesso() throws Exception {
        ProdutoResponseDTO item = Mockito.mock(ProdutoResponseDTO.class);
        Mockito.when(item.id()).thenReturn(1L);
        Page<ProdutoResponseDTO> pagina = new PageImpl<>(List.of(item), PageRequest.of(0, 12), 1);

        Mockito.when(produtoService.listarProdutos(eq("Teclado"), any(Pageable.class))).thenReturn(pagina);

        mockMvc.perform(get("/produtos")
            .param("nome", "Teclado")
            .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].id").value(1L));
    }

    // =========================================================================
    // TESTES DE ATUALIZAÇÃO (PUT /produtos/{id})
    // =========================================================================

    @Test
    void deveAtualizarProdutoComSucesso() throws Exception {
        ProdutoPutRequestDTO dto = new ProdutoPutRequestDTO(
            "Teclado Custom", "Switch Red", 420.00, 2L
        );
        ProdutoResponseDTO response = Mockito.mock(ProdutoResponseDTO.class);
        Mockito.when(response.id()).thenReturn(1L);

        Mockito.when(produtoService.atualizarProduto(1L, dto)).thenReturn(response);

        mockMvc.perform(put("/produtos/{id}", 1L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(dto))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void deveRetornarNotFoundAoAtualizarProdutoInexistente() throws Exception {
        ProdutoPutRequestDTO dto = new ProdutoPutRequestDTO(
            "Teclado Custom", "Switch Red", 420.00, 2L
        );

        Mockito.when(produtoService.atualizarProduto(99L, dto))
            .thenThrow(new ProdutoNaoEncontradoException("Produto não encontrado com ID: 99"));

        mockMvc.perform(put("/produtos/{id}", 99L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(dto))
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.title").value("Produto não encontrado"))
        .andExpect(jsonPath("$.detail").value("Produto não encontrado com ID: 99"))
        .andExpect(jsonPath("$.timestamp").exists());
    }

    // =========================================================================
    // TESTES DE EXCLUSÃO (DELETE /produtos/{id})
    // =========================================================================

    @Test
    void deveDeletarProdutoComSucesso() throws Exception {
        Mockito.doNothing().when(produtoService).deletarProduto(1L);

        mockMvc.perform(delete("/produtos/{id}", 1L))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
    }

    @Test
    void deveRetornarNotFoundAoDeletarProdutoInexistente() throws Exception {
        Mockito.doThrow(new ProdutoNaoEncontradoException("Produto não encontrado com ID: 99"))
            .when(produtoService).deletarProduto(99L);

        mockMvc.perform(delete("/produtos/{id}", 99L))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.title").value("Produto não encontrado"))
            .andExpect(jsonPath("$.detail").value("Produto não encontrado com ID: 99"))
            .andExpect(jsonPath("$.timestamp").exists());
    }
}