package com.ypisds.ecommerce_microsservices.produto_service.Exception.Exceptions;

public class ProdutoNaoEncontradoException extends RuntimeException {
    public ProdutoNaoEncontradoException(String message) {
        super(message);
    }
}