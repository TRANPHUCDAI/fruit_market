package com.laptrinhweb.demo.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.laptrinhweb.demo.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Integer> {

	List<Product> findByIsActiveTrue();

	Page<Product> findByIsActiveTrue(Pageable pageable);

	List<Product> findByCategory(String category);

	List<Product> findByTitleContainingIgnoreCaseOrCategoryContainingIgnoreCase(String ch, String ch2);

	Page<Product> findByCategory(Pageable pageable, String category);

	Page<Product> findByTitleContainingIgnoreCaseOrCategoryContainingIgnoreCase(String ch, String ch2,
			Pageable pageable);

	Page<Product> findByisActiveTrueAndTitleContainingIgnoreCaseOrCategoryContainingIgnoreCase(String ch, String ch2,
			Pageable pageable);

	@Query("SELECT p FROM Product p ORDER BY CASE WHEN p.expiryDate < CURRENT_DATE THEN 1 ELSE 0 END ASC, p.expiryDate ASC")
	Page<Product> findAllOrderByExpiryStatus(Pageable pageable);

	@Query("SELECT p FROM Product p WHERE p.title LIKE CONCAT('%', ?1, '%') OR p.category LIKE CONCAT('%', ?2, '%') ORDER BY CASE WHEN p.expiryDate < CURRENT_DATE THEN 1 ELSE 0 END ASC, p.expiryDate ASC")
	Page<Product> findBySearchOrderByExpiryStatus(String ch, String ch2, Pageable pageable);

	@Query("SELECT p FROM Product p WHERE p.isActive = true AND p.expiryDate > CURRENT_DATE")
	List<Product> findByIsActiveTrueAndNotExpired();

	@Query("SELECT p FROM Product p WHERE p.category = ?1 AND p.isActive = true AND p.expiryDate > CURRENT_DATE")
	List<Product> findByCategoryAndIsActiveTrueAndNotExpired(String category);

	@Query("SELECT p FROM Product p WHERE p.isActive = true AND p.expiryDate > CURRENT_DATE")
	Page<Product> findByIsActiveTrueAndNotExpired(Pageable pageable);

	@Query("SELECT p FROM Product p WHERE p.category = ?1 AND p.isActive = true AND p.expiryDate > CURRENT_DATE")
	Page<Product> findByCategoryAndIsActiveTrueAndNotExpired(String category, Pageable pageable);

	@Query("SELECT p FROM Product p WHERE p.isActive = true AND p.expiryDate > CURRENT_DATE AND (p.title LIKE CONCAT('%', ?1, '%') OR p.category LIKE CONCAT('%', ?2, '%'))")
	Page<Product> findByIsActiveTrueAndNotExpiredAndTitleContainingIgnoreCaseOrCategoryContainingIgnoreCase(String ch, String ch2, Pageable pageable);

	@Query("SELECT p FROM Product p WHERE p.isActive = true AND p.expiryDate > CURRENT_DATE AND (p.title LIKE CONCAT('%', ?1, '%') OR p.category LIKE CONCAT('%', ?2, '%'))")
	List<Product> findByIsActiveTrueAndNotExpiredAndTitleContainingIgnoreCaseOrCategoryContainingIgnoreCaseList(String ch, String ch2);
}
