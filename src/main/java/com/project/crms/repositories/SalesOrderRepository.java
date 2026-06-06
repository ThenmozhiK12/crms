package com.project.crms.repositories;

import com.project.crms.model.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SalesOrderRepository extends JpaRepository<SalesOrder, Integer> {
    List<SalesOrder> findByAccountId(Integer accountId);
    List<SalesOrder> findByAssignedTo(Integer assignedTo);
    List<SalesOrder> findByAssignedToIsNull();
    List<SalesOrder> findByCurrencyCode(String currencyCode);
}