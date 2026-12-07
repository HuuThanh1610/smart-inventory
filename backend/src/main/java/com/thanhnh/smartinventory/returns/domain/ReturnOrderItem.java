package com.thanhnh.smartinventory.returns.domain;

import com.thanhnh.smartinventory.common.domain.AuditableEntity;
import com.thanhnh.smartinventory.inventory.domain.Batch;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "return_order_items")
@SQLRestriction("deleted_at IS NULL")
public class ReturnOrderItem extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "return_order_id", nullable = false)
    private ReturnOrder returnOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private Batch batch;

    @Column(name = "returned_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal returnedQty;

    @Column(name = "good_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal goodQty = BigDecimal.ZERO;

    @Column(name = "damaged_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal damagedQty = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restock_location_id")
    private Location restockLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReturnDisposition disposition = ReturnDisposition.PENDING;
}
