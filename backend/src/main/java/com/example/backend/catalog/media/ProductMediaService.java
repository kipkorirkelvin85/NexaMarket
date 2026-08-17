package com.example.backend.catalog.media;

import com.example.backend.catalog.media.dto.ProductMediaResponse;
import com.example.backend.catalog.product.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.SellerProfile;
import com.example.backend.profile.seller.SellerProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Service
public class ProductMediaService {
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");
    private static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;
    private static final int MAX_IMAGES_PER_PRODUCT = 8;

    private final ProductRepository products;
    private final ProductImageRepository images;
    private final SellerProfileRepository sellers;
    private final Path mediaRoot;
    private final String publicApiBaseUrl;

    public ProductMediaService(
            ProductRepository products,
            ProductImageRepository images,
            SellerProfileRepository sellers,
            @Value("${app.media.storage-root:./nexamarket-media}") String storageRoot,
            @Value("${app.media.public-api-base-url:http://localhost:8080/api/v1}") String publicApiBaseUrl
    ) {
        this.products = products;
        this.images = images;
        this.sellers = sellers;
        this.mediaRoot = Paths.get(storageRoot).toAbsolutePath().normalize();
        this.publicApiBaseUrl = publicApiBaseUrl.replaceAll("/+$", "");
    }

    @Transactional(readOnly = true)
    public List<ProductMediaResponse> listForSeller(Jwt jwt, Long productId) {
        Product product = ownedProduct(jwt, productId, false);
        return images.findByProductIdOrderByDisplayOrderAsc(product.getId()).stream().map(this::response).toList();
    }

    @Transactional
    public List<ProductMediaResponse> upload(Jwt jwt, Long productId, List<MultipartFile> files) {
        Product product = ownedProduct(jwt, productId, true);
        if (files == null || files.isEmpty()) throw new IllegalArgumentException("Select at least one image to upload.");

        List<ProductImage> existing = images.findByProductIdOrderByDisplayOrderAsc(productId);
        if (existing.size() + files.size() > MAX_IMAGES_PER_PRODUCT) {
            throw new IllegalArgumentException("A product can have at most " + MAX_IMAGES_PER_PRODUCT + " images.");
        }

        int nextOrder = existing.stream().mapToInt(ProductImage::getDisplayOrder).max().orElse(-1) + 1;
        boolean hasPrimary = existing.stream().anyMatch(ProductImage::isPrimaryImage);
        List<ProductImage> created = new ArrayList<>();

        for (MultipartFile file : files) {
            validate(file);
            String extension = "image/png".equals(file.getContentType()) ? ".png" : ".jpg";
            String storageKey = productId + "/" + UUID.randomUUID() + extension;
            Path target = safeResolve(storageKey);
            try {
                Files.createDirectories(target.getParent());
                try (var input = file.getInputStream()) {
                    Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                throw new IllegalStateException("Unable to store the uploaded image.", ex);
            }

            ProductImage image = new ProductImage();
            image.setProduct(product);
            image.setStorageKey(storageKey);
            image.setOriginalFilename(cleanFilename(file.getOriginalFilename()));
            image.setContentType(file.getContentType());
            image.setFileSize(file.getSize());
            image.setDisplayOrder(nextOrder++);
            image.setPrimaryImage(!hasPrimary && created.isEmpty());
            image.setImageUrl("pending");
            images.save(image);
            image.setImageUrl(publicApiBaseUrl + "/media/product-images/" + image.getId());
            created.add(image);
        }
        return images.findByProductIdOrderByDisplayOrderAsc(productId).stream().map(this::response).toList();
    }

    @Transactional
    public List<ProductMediaResponse> setPrimary(Jwt jwt, Long productId, Long imageId) {
        Product product = ownedProduct(jwt, productId, true);
        List<ProductImage> rows = images.findByProductIdOrderByDisplayOrderAsc(product.getId());
        if (rows.stream().noneMatch(i -> i.getId().equals(imageId))) throw new ResourceNotFoundException("Product image not found.");
        ProductImage selected = rows.stream().filter(row -> row.getId().equals(imageId)).findFirst().orElseThrow();
        selected.setPrimaryImage(true);
        selected.setDisplayOrder(0);
        int order = 1;
        for (ProductImage row : rows) {
            if (row.getId().equals(imageId)) continue;
            row.setPrimaryImage(false);
            row.setDisplayOrder(order++);
        }
        return images.findByProductIdOrderByDisplayOrderAsc(productId).stream().map(this::response).toList();
    }

    @Transactional
    public List<ProductMediaResponse> reorder(Jwt jwt, Long productId, List<Long> imageIds) {
        Product product = ownedProduct(jwt, productId, true);
        List<ProductImage> rows = images.findByProductIdOrderByDisplayOrderAsc(product.getId());
        Set<Long> existingIds = new HashSet<>(rows.stream().map(ProductImage::getId).toList());
        if (imageIds.size() != rows.size() || !existingIds.equals(new HashSet<>(imageIds))) {
            throw new IllegalArgumentException("Image order must contain every product image exactly once.");
        }
        Map<Long, ProductImage> byId = new HashMap<>();
        rows.forEach(row -> byId.put(row.getId(), row));
        for (int index = 0; index < imageIds.size(); index++) byId.get(imageIds.get(index)).setDisplayOrder(index);
        return images.findByProductIdOrderByDisplayOrderAsc(productId).stream().map(this::response).toList();
    }

    @Transactional
    public void delete(Jwt jwt, Long productId, Long imageId) {
        Product product = ownedProduct(jwt, productId, true);
        ProductImage image = images.findById(imageId).orElseThrow(() -> new ResourceNotFoundException("Product image not found."));
        if (!image.getProduct().getId().equals(product.getId())) throw new ResourceNotFoundException("Product image not found.");
        boolean wasPrimary = image.isPrimaryImage();
        deleteFileIfUploaded(image);
        images.delete(image);
        List<ProductImage> remaining = images.findByProductIdOrderByDisplayOrderAsc(productId);
        for (int i = 0; i < remaining.size(); i++) remaining.get(i).setDisplayOrder(i);
        if (wasPrimary && !remaining.isEmpty()) remaining.get(0).setPrimaryImage(true);
    }

    @Transactional(readOnly = true)
    public StoredMedia load(Long imageId) {
        ProductImage image = images.findById(imageId).orElseThrow(() -> new ResourceNotFoundException("Product image not found."));
        if (!image.isUploadedMedia()) throw new ResourceNotFoundException("Uploaded media not found.");
        Path path = safeResolve(image.getStorageKey());
        if (!Files.exists(path) || !Files.isRegularFile(path)) throw new ResourceNotFoundException("Uploaded media file not found.");
        Resource resource = new FileSystemResource(path);
        return new StoredMedia(resource, image.getContentType(), image.getOriginalFilename(), image.getFileSize());
    }

    private Product ownedProduct(Jwt jwt, Long productId, boolean requireVerified) {
        Long userId = Long.valueOf(jwt.getSubject());
        SellerProfile seller = sellers.findByUserId(userId).orElseThrow(() -> new ResourceNotFoundException("Seller profile not found."));
        if (requireVerified && seller.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new IllegalStateException("Seller must be verified before managing product media.");
        }
        Product product = products.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (!product.getSeller().getId().equals(seller.getId())) throw new ResourceNotFoundException("Product not found.");
        if (product.getStatus() == ProductStatus.ARCHIVED || product.getStatus() == ProductStatus.SUSPENDED) {
            throw new IllegalStateException("Product media cannot be changed in its current status.");
        }
        return product;
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Uploaded image is empty.");
        if (file.getSize() > MAX_FILE_SIZE) throw new IllegalArgumentException("Each product image must be 5 MB or smaller.");
        if (!ALLOWED_TYPES.contains(file.getContentType())) throw new IllegalArgumentException("Only JPEG and PNG product images are supported.");
    }

    private Path safeResolve(String storageKey) {
        Path path = mediaRoot.resolve("product-images").resolve(storageKey).normalize();
        Path root = mediaRoot.resolve("product-images").normalize();
        if (!path.startsWith(root)) throw new IllegalStateException("Invalid media storage path.");
        return path;
    }

    private String cleanFilename(String value) {
        String name = value == null ? "product-image" : Paths.get(value).getFileName().toString();
        return name.replaceAll("[^A-Za-z0-9._ -]", "_");
    }

    private void deleteFileIfUploaded(ProductImage image) {
        if (!image.isUploadedMedia()) return;
        try {
            Files.deleteIfExists(safeResolve(image.getStorageKey()));
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to delete the stored image.", ex);
        }
    }

    private ProductMediaResponse response(ProductImage image) {
        return new ProductMediaResponse(
                image.getId(), image.getImageUrl(), image.getOriginalFilename(), image.getContentType(), image.getFileSize(),
                image.getDisplayOrder(), image.isPrimaryImage(), image.isUploadedMedia()
        );
    }

    public record StoredMedia(Resource resource, String contentType, String originalFilename, Long fileSize) {}
}
