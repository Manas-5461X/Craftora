package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        return write(new SellerProfile(), request.shopName(), request.email(),
            request.description(), request.categories());
    }

    public SellerProfilePageResponse findAll(int page, int size) {
        var result = sellerProfileRepository.findAll(PageRules.page(page, size));
        return SellerProfilePageResponse.from(result.map(this::toResponse));
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        return write(getProfileOrThrow(id), request.shopName(), request.email(),
            request.description(), request.categories());
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile existing = getProfileOrThrow(id);

        if (request.email() != null) {
            ensureEmailAvailable(request.email(), id);
            existing.setEmail(request.email());
        }
        if (request.shopName() != null) {
            existing.setShopName(request.shopName());
        }
        if (request.description() != null) {
            existing.setDescription(request.description());
        }
        if (request.categories() != null) {
            existing.setCategories(new LinkedHashSet<>(request.categories()));
        }

        return saveProfile(existing);
    }

    public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
        var result = sellerProfileRepository.findDistinctByTag(PageRules.tag(tag), PageRules.page(page, size));
        return SellerProfilePageResponse.from(result.map(this::toResponse));
    }

    private SellerProfileResponse write(
        SellerProfile profile,
        String shopName,
        String email,
        String description,
        List<String> categories
    ) {
        ensureEmailAvailable(email, profile.getId());
        profile.setShopName(shopName);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setCategories(new LinkedHashSet<>(categories));
        return saveProfile(profile);
    }

    private SellerProfile getProfileOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
            .orElseThrow(() -> new SellerProfileNotFoundException("Seller profile " + id + " does not exist"));
    }

    private SellerProfileResponse saveProfile(SellerProfile profile) {
        try {
            return toResponse(sellerProfileRepository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            // A competing request may commit after the case-insensitive lookup.
            if (ex.getCause() instanceof ConstraintViolationException violation
                && "23505".equals(violation.getSQLState())) {
                throw new DuplicateSellerProfileEmailException("Contact email is already in use");
            }
            throw ex;
        }
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        sellerProfileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (!found.getId().equals(currentId)) {
                throw new DuplicateSellerProfileEmailException("Contact email is already in use");
            }
        });
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(
            profile.getId(),
            profile.getShopName(),
            profile.getEmail(),
            profile.getDescription(),
            new LinkedHashSet<>(profile.getCategories())
        );
    }
}
