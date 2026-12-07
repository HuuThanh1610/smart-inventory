package com.thanhnh.smartinventory.outbound.domain;

import com.thanhnh.smartinventory.common.domain.AuditableEntity;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "pick_lists")
@SQLRestriction("deleted_at IS NULL")
public class PickList extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "pick_number", nullable = false, unique = true, length = 40)
    private String pickNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sales_order_id", nullable = false, unique = true)
    private SalesOrder salesOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PickListStatus status = PickListStatus.PENDING;

    @Column(name = "assigned_to", length = 80)
    private String assignedTo;

    @Column(name = "completed_at")
    private Instant completedAt;

    @OneToMany(mappedBy = "pickList", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<PickTask> tasks = new LinkedHashSet<>();

    public void addTask(PickTask task) {
        task.setPickList(this);
        tasks.add(task);
    }
}
