package poly.edu.service;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import poly.edu.entity.Product;
import poly.edu.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public List<Product> findAll(Sort sort) {
        return productRepository.findAll(sort);
    }

    public Optional<Product> findById(Integer id) {
        return productRepository.findById(id);
    }

    public Product save(Product entity) {
        return productRepository.save(entity);
    }

    public void deleteById(Integer id) {
        productRepository.deleteById(id);
    }

    public long count() {
        return productRepository.count();
    }

    public Page<Product> findAll(Pageable pageable) {
        return productRepository.findAll(pageable);
    }

    public Page<Product> findByActiveTrue(Pageable pageable) {
        return productRepository.findByActiveTrue(pageable);
    }

    public Page<Product> findByCategory_Id(String categoryId, Pageable pageable) {
        return productRepository.findByCategory_Id(categoryId, pageable);
    }

    public Page<Product> searchAdvanced(String keyword, String categoryId, Double minPrice, Double maxPrice, Boolean active, Pageable pageable) {
        return productRepository.searchAdvanced(keyword, categoryId, minPrice, maxPrice, active, pageable);
    }
}
