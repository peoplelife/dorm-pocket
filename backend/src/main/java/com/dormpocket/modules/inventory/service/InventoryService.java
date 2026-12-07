package com.dormpocket.modules.inventory.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.common.web.PageResponse;
import com.dormpocket.modules.inventory.dto.InventoryDtos.Adjustment;
import com.dormpocket.modules.inventory.dto.InventoryDtos.AdjustmentInput;
import com.dormpocket.modules.inventory.dto.InventoryDtos.InventoryItem;
import com.dormpocket.modules.inventory.dto.InventoryDtos.Movement;
import com.dormpocket.modules.inventory.mapper.InventoryMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {
    private final InventoryMapper mapper;

    public InventoryService(InventoryMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryItem> inventory(Long productId, int page, int pageSize) {
        return new PageResponse<>(mapper.inventory(productId, pageSize, offset(page, pageSize)),
                page, pageSize, mapper.countInventory(productId));
    }

    @Transactional(readOnly = true)
    public PageResponse<Movement> movements(long skuId, int page, int pageSize) {
        if (mapper.findSku(skuId) == null) {
            throw missingSku();
        }
        return new PageResponse<>(mapper.movements(skuId, pageSize, offset(page, pageSize)),
                page, pageSize, mapper.countMovements(skuId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdjustmentResult adjust(long skuId, long actorId, String keyHeader, AdjustmentInput input) {
        String key = normalizeKey(keyHeader);
        String reason = input.reason().strip();
        if (input.onHandDelta() == 0 || reason.isEmpty() || reason.codePointCount(0, reason.length()) > 240
                || reason.codePoints().anyMatch(code -> code >= 0xd800 && code <= 0xdfff)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "库存变化量不能为零，调整原因需为 1 至 240 个字符");
        }
        String hash = requestHash(skuId, actorId, input.onHandDelta(), reason);
        var stock = mapper.lockStock(skuId);
        if (stock == null) {
            throw missingSku();
        }
        var previous = mapper.existing(actorId, skuId, key);
        if (previous != null) {
            if (!hash.equals(previous.requestHash())) {
                throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", "相同幂等键已被用于不同的库存调整");
            }
            return result(previous.id(), skuId, stock.stockOnHand(), stock.stockReserved(), false);
        }
        long next = (long) stock.stockOnHand() + input.onHandDelta();
        if (next < stock.stockReserved() || next > Integer.MAX_VALUE) {
            throw new ApiException(HttpStatus.CONFLICT, "INVENTORY_CONFLICT", "实际库存不能少于占用库存或超出上限");
        }
        mapper.setOnHand(skuId, (int) next);
        mapper.insertAdjustment(skuId, input.onHandDelta(), reason, actorId, key, hash);
        long movementId = mapper.existing(actorId, skuId, key).id();
        return result(movementId, skuId, (int) next, stock.stockReserved(), true);
    }

    private static AdjustmentResult result(long movementId, long skuId, int hand, int reserved, boolean created) {
        return new AdjustmentResult(new Adjustment(Long.toString(movementId), Long.toString(skuId), hand, reserved), created);
    }

    private static long offset(int page, int pageSize) {
        return ((long) page - 1) * pageSize;
    }

    private static ApiException missingSku() {
        return new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "商品规格不存在");
    }

    private static String normalizeKey(String input) {
        if (input != null && input.length() == 36) {
            try {
                String uuid = UUID.fromString(input).toString();
                if (uuid.equalsIgnoreCase(input)) {
                    return uuid;
                }
            } catch (IllegalArgumentException ignored) {
                // Invalid UUID uses the same response as a missing one.
            }
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "IDEMPOTENCY_KEY_REQUIRED", "需要标准 UUID 格式的 Idempotency-Key");
    }

    private static String requestHash(long skuId, long actorId, int delta, String reason) {
        try {
            String content = skuId + ":" + actorId + ":" + delta + ":" + reason;
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 unavailable", error);
        }
    }

    public record AdjustmentResult(Adjustment data, boolean created) {}
}
