package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String email = request.email().trim();
        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile();
        profile.setShopName(request.shopName().trim());
        profile.setEmail(email);
        profile.setDescription(trimOrNull(request.description()));
        profile.setCategories(trimSet(request.categories()));

        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> findAll() {
        return sellerProfileRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile existing = getProfileOrThrow(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);

        existing.setShopName(request.shopName().trim());
        existing.setEmail(email);
        existing.setDescription(trimOrNull(request.description()));
        existing.setCategories(trimSet(request.categories()));

        return saveProfile(existing);
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile existing = getProfileOrThrow(id);

        // Null fields (including explicit JSON nulls) leave the existing values untouched.
        if (request.shopName() != null) {
            if (request.shopName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "shopName cannot be blank");
            }
            existing.setShopName(request.shopName().trim());
        }
        if (request.email() != null) {
            // @Email allows empty strings, so reject blank emails explicitly.
            if (request.email().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email cannot be blank");
            }
            String email = request.email().trim();
            ensureEmailAvailable(email, id);
            existing.setEmail(email);
        }
        if (request.description() != null) {
            existing.setDescription(request.description().trim());
        }
        if (request.categories() != null) {
            if (request.categories().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categories cannot be empty");
            }
            existing.setCategories(trimSet(request.categories()));
        }

        return saveProfile(existing);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag cannot be blank");
        }
        return sellerProfileRepository.findDistinctByTag(tag.trim()).stream()
            .map(this::toResponse)
            .toList();
    }

    private SellerProfile getProfileOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile not found"));
    }

    private SellerProfileResponse saveProfile(SellerProfile profile) {
        try {
            return toResponse(sellerProfileRepository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            // A competing request may commit after the case-insensitive lookup.
            if (ex.getCause() instanceof ConstraintViolationException violation
                && "23505".equals(violation.getSQLState())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use", ex);
            }
            throw ex;
        }
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        sellerProfileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentId == null || !found.getId().equals(currentId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
            }
        });
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }

    private Set<String> trimSet(Set<String> values) {
        return values.stream()
            .map(String::trim)
            .collect(Collectors.toCollection(LinkedHashSet::new));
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
