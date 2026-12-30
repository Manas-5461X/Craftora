package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(
        ProductRepository productRepository,
        SellerProfileRepository sellerProfileRepository
    ) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        return write(new Product(), request.name(), request.description(),
            request.tags(), request.ownerId());
    }

    public ProductPageResponse findAll(int page, int size) {
        var result = productRepository.findAll(PageRules.page(page, size));
        return ProductPageResponse.from(result.map(this::toResponse));
    }

    public ProductResponse findById(Long id) {
        return toResponse(getProductOrThrow(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        return write(getProductOrThrow(id), request.name(), request.description(),
            request.tags(), request.ownerId());
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product existing = getProductOrThrow(id);

        if (request.ownerId() != null) {
            existing.setOwner(getOwnerOrThrow(request.ownerId()));
        }
        if (request.name() != null) {
            existing.setName(request.name());
        }
        if (request.description() != null) {
            existing.setDescription(request.description());
        }
        if (request.tags() != null) {
            existing.setTags(new LinkedHashSet<>(request.tags()));
        }

        return toResponse(productRepository.save(existing));
    }

    public ProductPageResponse searchByTag(String tag, int page, int size) {
        var result = productRepository.findDistinctByTag(PageRules.tag(tag), PageRules.page(page, size));
        return ProductPageResponse.from(result.map(this::toResponse));
    }

    public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
        var pageable = PageRules.page(page, size);
        // Distinguish an unknown owner (404) from an existing owner with no listings (200 empty page).
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new SellerProfileNotFoundException("Owner " + ownerId + " does not exist");
        }
        return ProductPageResponse.from(productRepository.findByOwner_Id(ownerId, pageable).map(this::toResponse));
    }

    private ProductResponse write(
        Product product,
        String name,
        String description,
        List<String> tags,
        Long ownerId
    ) {
        product.setOwner(getOwnerOrThrow(ownerId));
        product.setName(name);
        product.setDescription(description);
        product.setTags(new LinkedHashSet<>(tags));
        return toResponse(productRepository.save(product));
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException("Product " + id + " does not exist"));
    }

    private SellerProfile getOwnerOrThrow(Long ownerId) {
        return sellerProfileRepository.findById(ownerId)
            .orElseThrow(() -> new SellerProfileNotFoundException("Owner " + ownerId + " does not exist"));
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
            product.getId(),
            product.getName(),
            product.getDescription(),
            new LinkedHashSet<>(product.getTags()),
            product.getOwner().getId()
        );
    }
}
