package com.productapp.catalog.product.controller;

import com.productapp.catalog.common.ApiException;
import com.productapp.catalog.product.dto.PageResponse;
import com.productapp.catalog.product.dto.ProductRequest;
import com.productapp.catalog.product.dto.ProductResponse;
import com.productapp.catalog.product.service.ProductFilter;
import com.productapp.catalog.product.service.ProductService;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * Java has no async/await, so every database call runs as a CompletableFuture
 * on the application executor (virtual threads) and the request thread is
 * released.
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

	private static final int MAX_PAGE_SIZE = 100;

	private final ProductService service;
	private final Executor executor;

	public ProductController(ProductService service, @Qualifier("applicationTaskExecutor") Executor executor) {
		this.service = service;
		this.executor = executor;
	}

	/** List and search: every filter is optional. */
	@GetMapping
	public CompletableFuture<PageResponse<ProductResponse>> search(@RequestParam(required = false) String name,
			@RequestParam(required = false) BigDecimal minPrice, @RequestParam(required = false) BigDecimal maxPrice,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "page must be >= 0 and size between 1 and 100");
		}
		if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "minPrice cannot be greater than maxPrice");
		}
		ProductFilter filter = new ProductFilter(name, minPrice, maxPrice);
		return async(() -> service.search(filter, page, size));
	}

	@GetMapping("/{id}")
	public CompletableFuture<ProductResponse> get(@PathVariable int id) {
		return async(() -> service.get(id));
	}

	@PostMapping
	public CompletableFuture<ResponseEntity<ProductResponse>> create(@Valid @RequestBody ProductRequest request) {
		return async(() -> {
			ProductResponse created = service.create(request);
			return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
		});
	}

	@PutMapping("/{id}")
	public CompletableFuture<ProductResponse> update(@PathVariable int id, @Valid @RequestBody ProductRequest request) {
		return async(() -> service.update(id, request));
	}

	@DeleteMapping("/{id}")
	public CompletableFuture<ResponseEntity<Void>> delete(@PathVariable int id) {
		return async(() -> {
			service.delete(id);
			return ResponseEntity.noContent().build();
		});
	}

	private <T> CompletableFuture<T> async(Supplier<T> task) {
		return CompletableFuture.supplyAsync(task, executor);
	}
}
