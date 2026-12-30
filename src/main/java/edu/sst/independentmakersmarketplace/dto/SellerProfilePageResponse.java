package edu.sst.independentmakersmarketplace.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record SellerProfilePageResponse(
    List<SellerProfileResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean first,
    boolean last
) {
    public static SellerProfilePageResponse from(Page<SellerProfileResponse> result) {
        boolean empty = result.getTotalElements() == 0;
        return new SellerProfilePageResponse(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            empty || result.isFirst(),
            empty || result.isLast()
        );
    }
}
