package com.shopsphere.api.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsphere.api.dto.requestDTO.ProductRequestDTO;
import com.shopsphere.api.dto.requestDTO.StockUpdateRequestDTO;
import com.shopsphere.api.dto.responseDTO.ProductResponseDTO;
import com.shopsphere.api.services.FileStorageService;
import com.shopsphere.api.services.InventoryService;
import com.shopsphere.api.services.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
@Tag(name = "Product", description = "Endpoints for product management and retrieval")
public class ProductController {

    private final ProductService productService;
    private final FileStorageService fileStorageService;
    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;

    @GetMapping
    @Operation(summary = "Get all products", description = "Retrieves a list of all available products.")
    public ResponseEntity<List<ProductResponseDTO>> getAllProducts() {
        log.info("Fetching all products");
        List<ProductResponseDTO> products = productService.getAllProducts();
        products.forEach(this::populateInventoryData);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID", description = "Retrieves detailed information about a specific product.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<ProductResponseDTO> getProductById(@PathVariable String id) {
        log.debug("Fetching product details for ID: {}", id);
        return productService.getProductById(id)
                .map(product -> {
                    populateInventoryData(product);
                    return ResponseEntity.ok(product);
                })
                .orElseGet(() -> {
                    log.error("Product not found with ID: {}", id);
                    return ResponseEntity.notFound().build();
                });
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(consumes = { "multipart/form-data" })
    @Operation(summary = "Create product with image", description = "Creates a new product with an optional image upload.")
    public ResponseEntity<ProductResponseDTO> createProductWithImage(
            @RequestPart("product") String productJson,
            @RequestPart(value = "image", required = false) MultipartFile image)
            throws IOException {
        log.info("Creating product with possible image upload");
        ProductRequestDTO productRequest = objectMapper.readValue(productJson, ProductRequestDTO.class);

        if (image != null && !image.isEmpty()) {
            String imagePath = fileStorageService.saveFile(image);
            productRequest.setPreviewImage(imagePath);
            log.info("Image uploaded and saved to: {}", imagePath);
        }

        ProductResponseDTO savedProduct = productService.saveProduct(productRequest);

        // Handle Inventory
        inventoryService.initializeInventory(savedProduct.getProductId(),
                productRequest.getStockLevel(),
                productRequest.getReorderThreshold());

        populateInventoryData(savedProduct);
        log.info("Product created successfully with ID: {}", savedProduct.getProductId());
        return ResponseEntity.ok(savedProduct);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @Operation(summary = "Create product", description = "Creates a new product without an image.")
    public ResponseEntity<ProductResponseDTO> saveProduct(@RequestBody ProductRequestDTO productRequest) {
        log.info("Creating product without image upload");
        ProductResponseDTO savedProduct = productService.saveProduct(productRequest);

        // Handle Inventory
        inventoryService.initializeInventory(savedProduct.getProductId(),
                productRequest.getStockLevel(),
                productRequest.getReorderThreshold());

        populateInventoryData(savedProduct);
        log.info("Product created successfully with ID: {}", savedProduct.getProductId());
        return ResponseEntity.ok(savedProduct);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete product", description = "Deletes a product and its inventory.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Product deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<Void> deleteProduct(@PathVariable String id) {
        log.info("Deleting product ID: {}", id);
        productService.deleteProduct(id);
        inventoryService.deleteInventory(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    @Operation(summary = "Update product", description = "Updates an existing product's details.")
    public ResponseEntity<ProductResponseDTO> updateProduct(@PathVariable String id,
            @RequestBody ProductRequestDTO productRequest) {
        log.info("Updating product ID: {}", id);
        ProductResponseDTO updatedProduct = productService.updateProduct(id, productRequest);

        // Handle Inventory Update if provided
        if (productRequest.getStockLevel() != null || productRequest.getReorderThreshold() != null) {
            StockUpdateRequestDTO stockUpdate = new StockUpdateRequestDTO();
            stockUpdate.setQuantity(productRequest.getStockLevel());
            stockUpdate.setThreshold(productRequest.getReorderThreshold());
            inventoryService.updateInventory(id, stockUpdate);
        }

        populateInventoryData(updatedProduct);
        return ResponseEntity.ok(updatedProduct);
    }

    private void populateInventoryData(ProductResponseDTO product) {
        try {
            var inventory = inventoryService.getInventory(product.getProductId());
            if (inventory != null) {
                product.setStockLevel(inventory.getQuantity());
                product.setReorderThreshold(inventory.getReorderThreshold());
            }
        } catch (Exception e) {
            log.error("Failed to fetch inventory for product ID: {}", product.getProductId(), e);
            product.setStockLevel(0);
            product.setReorderThreshold(0);
        }
    }
}
