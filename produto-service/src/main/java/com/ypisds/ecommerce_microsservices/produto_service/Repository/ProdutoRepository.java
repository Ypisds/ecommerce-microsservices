package com.ypisds.ecommerce_microsservices.produto_service.Repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ypisds.ecommerce_microsservices.produto_service.Model.Produto;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    
    @Query("select p from Produto p where lower(p.nome) like lower(concat('%', :nome, '%'))")
    Page<Produto> encontrarProdutosPorNome(@Param("nome") String nome, Pageable pageable);

    Optional<Produto> findBySlug(String slug);
}
