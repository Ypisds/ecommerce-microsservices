package com.ypisds.ecommerce_microsservices.produto_service.Dto.Request;

public record ProdutoPutRequestDTO
(
    String nome,
    String descricao,
    Double preco,
    Long categoriaId
) 
{}
