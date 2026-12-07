package com.thanhnh.smartinventory.outbound.domain;

import com.thanhnh.smartinventory.common.domain.AuditableEntity;
import com.thanhnh.smartinventory.product.domain.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "sales_order_items")
@SQLRestriction("deleted_at IS NULL")
public class SalesOrderItem extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sales_order_id", nullable = false)
    private SalesOrder salesOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "ordered_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal orderedQty;

    @Column(name = "allocated_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal allocatedQty = BigDecimal.ZERO;

    @Column(name = "picked_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal pickedQty = BigDecimal.ZERO;

    @Column(name = "packed_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal packedQty = BigDecimal.ZERO;
}
