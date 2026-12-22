package com.productapp.catalog.product.service;

import com.productapp.catalog.common.NotFoundException;
import com.productapp.catalog.product.dto.PageResponse;
import com.productapp.catalog.product.dto.ProductRequest;
import com.productapp.catalog.product.dto.ProductResponse;
import com.productapp.catalog.product.entity.Product;
import com.productapp.catalog.product.repository.ProductRepository;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

// Reads are cached. Writes clear the caches after the repository has committed.
@Service
public class ProductService {

	private static final Logger log = LogManager.getLogger(ProductService.class);

	private final ProductRepository repository;

	public ProductService(ProductRepository repository) {
		this.repository = repository;
	}

	@Cacheable("productSearch")
	public PageResponse<ProductResponse> search(ProductFilter filter, int page, int size) {
		PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
		Page<Product> result = repository.findAll(filter.toSpecification(), pageable);
		return new PageResponse<>(result.getContent().stream().map(ProductResponse::from).toList(), page, size,
				result.getTotalElements(), result.getTotalPages());
	}

	@Cacheable("products")
	public ProductResponse get(int id) {
		return ProductResponse.from(find(id));
	}

	@CacheEvict(cacheNames = "productSearch", allEntries = true)
	public ProductResponse create(ProductRequest request) {
		Product saved = repository.save(apply(new Product(), request));
		log.info("Created product {}", saved.getId());
		return ProductResponse.from(saved);
	}

	@Caching(evict = { @CacheEvict(cacheNames = "products", key = "#id"),
			@CacheEvict(cacheNames = "productSearch", allEntries = true) })
	public ProductResponse update(int id, ProductRequest request) {
		Product saved = repository.save(apply(find(id), request));
		log.info("Updated product {}", id);
		return ProductResponse.from(saved);
	}

	@Caching(evict = { @CacheEvict(cacheNames = "products", key = "#id"),
			@CacheEvict(cacheNames = "productSearch", allEntries = true) })
	public void delete(int id) {
		repository.delete(find(id));
		log.info("Deleted product {}", id);
	}

	private Product find(int id) {
		return repository.findById(id).orElseThrow(() -> new NotFoundException("Product " + id + " not found"));
	}

	private static Product apply(Product product, ProductRequest request) {
		product.setName(request.name().trim());
		product.setDescription(request.description());
		product.setPrice(request.price());
		return product;
	}
}
