package com.yunxi.one.admin;

import com.yunxi.one.admin.BatchDeleteRequest;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.model.PageQuery;
import com.yunxi.one.common.model.PageResult;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.validation.Valid;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
@RequireAdmin
public class AdminOrderController {
    private final AdminOrderService orderService;

    public AdminOrderController(AdminOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ApiResponse<PageResult<AdminOrderView>> listOrders(@Valid PageQuery query,
                                                              @RequestParam(required = false) String keyword,
                                                              @RequestParam(required = false) String status,
                                                              @RequestParam(required = false) String startDate,
                                                              @RequestParam(required = false) String endDate) {
        return ApiResponse.ok(orderService.listOrders(query, keyword, status, startDate, endDate));
    }

    @DeleteMapping
    public ApiResponse<Map<String, Object>> deleteOrders(@Valid @RequestBody BatchDeleteRequest request) {
        int deleted = orderService.deleteOrders(request.getIds());
        return ApiResponse.ok(Map.of("deleted", deleted));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> orderStats() {
        return ApiResponse.ok(orderService.getOrderStats());
    }

    @DeleteMapping("/pending")
    public ApiResponse<Map<String, Object>> clearPendingOrders() {
        int deleted = orderService.clearPendingOrders();
        return ApiResponse.ok(Map.of("deleted", deleted));
    }
}

@Service
class AdminOrderService {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<AdminOrderView> rowMapper = (rs, rowNum) -> new AdminOrderView(
            rs.getLong("id"), rs.getLong("user_id"), rs.getString("phone"),
            rs.getString("package_type"), rs.getBigDecimal("amount"), rs.getLong("remaining_quota"),
            rs.getString("pay_status"), rs.getString("order_no"), rs.getString("pay_method"),
            rs.getString("transaction_id"), toOffsetDateTime(rs.getTimestamp("create_time")),
            toOffsetDateTime(rs.getTimestamp("pay_time")));

    AdminOrderService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    PageResult<AdminOrderView> listOrders(PageQuery query, String keyword, String status,
                                         String startDate, String endDate) {
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        String likePattern = hasKeyword ? "%" + keyword.trim() + "%" : null;
        boolean hasStatus = status != null && !status.isBlank();
        boolean hasStartDate = startDate != null && !startDate.isBlank();
        boolean hasEndDate = endDate != null && !endDate.isBlank();

        String countSql = "SELECT COUNT(*) FROM user_order o LEFT JOIN sys_user u ON u.id = o.user_id "
                + "WHERE o.is_deleted = 0 AND o.admin_hidden = 0";
        String dataSql = """
                SELECT o.id, o.user_id, u.phone, o.package_type, o.amount, o.remaining_quota,
                    o.pay_status, o.order_no, o.pay_method, o.transaction_id, o.create_time, o.pay_time
                FROM user_order o
                LEFT JOIN sys_user u ON u.id = o.user_id
                WHERE o.is_deleted = 0 AND o.admin_hidden = 0
                """;

        if (hasKeyword) {
            String where = " AND (u.phone LIKE ? OR o.order_no LIKE ?)";
            countSql += where;
            dataSql += where;
        }
        if (hasStatus) {
            String where = " AND o.pay_status = ?";
            countSql += where;
            dataSql += where;
        }
        if (hasStartDate) {
            String where = " AND o.create_time >= ?";
            countSql += where;
            dataSql += where;
        }
        if (hasEndDate) {
            String where = " AND o.create_time < ?";
            countSql += where;
            dataSql += where;
        }

        List<Object> countParams = new ArrayList<>();
        if (hasKeyword) { countParams.add(likePattern); countParams.add(likePattern); }
        if (hasStatus) { countParams.add(status.trim()); }
        if (hasStartDate) { countParams.add(startDate.trim()); }
        if (hasEndDate) { countParams.add(endDate.trim()); }

        Long total = jdbcTemplate.queryForObject(countSql,
                countParams.isEmpty() ? new Object[]{} : countParams.toArray(), Long.class);

        dataSql += " ORDER BY o.id DESC LIMIT ? OFFSET ?";

        List<Object> params = new ArrayList<>();
        if (hasKeyword) { params.add(likePattern); params.add(likePattern); }
        if (hasStatus) { params.add(status.trim()); }
        if (hasStartDate) { params.add(startDate.trim()); }
        if (hasEndDate) { params.add(endDate.trim()); }
        params.add(query.getPageSize());
        params.add(query.offset());

        List<AdminOrderView> orders = jdbcTemplate.query(dataSql, rowMapper, params.toArray());
        return PageResult.of(orders, total == null ? 0 : total, query);
    }

    public int deleteOrders(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        String placeholders = ids.stream().map(id -> "?").reduce((a, b) -> a + "," + b).orElse("");
        String inClause = "WHERE id IN (" + placeholders + ")";
        Object[] args = ids.toArray();

        // 已支付订单：软删除（保留财务凭证）
        int softDeleted = jdbcTemplate.update("UPDATE user_order "
                + "SET admin_hidden = 1, is_deleted = 1, update_time = NOW(3) "
                + inClause + " AND pay_status = 'PAID'", args);
        // 未支付订单：硬删除（无业务价值）
        int hardDeleted = jdbcTemplate.update("DELETE FROM user_order " + inClause + " AND pay_status != 'PAID'", args);
        return softDeleted + hardDeleted;
    }

    public int clearPendingOrders() {
        return jdbcTemplate.update("DELETE FROM user_order WHERE pay_status = 'PENDING' AND is_deleted = 0");
    }

    public Map<String, Object> getOrderStats() {
        Integer totalOrders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_order WHERE is_deleted = 0 AND admin_hidden = 0", Integer.class);
        Integer paidOrders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_order WHERE is_deleted = 0 AND admin_hidden = 0 AND pay_status = 'PAID'",
                Integer.class);
        Double totalRevenue = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM user_order WHERE is_deleted = 0 AND admin_hidden = 0 "
                        + "AND pay_status = 'PAID'", Double.class);
        Integer todayOrders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_order WHERE is_deleted = 0 AND admin_hidden = 0 "
                        + "AND DATE(create_time) = CURDATE()", Integer.class);
        Double todayRevenue = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM user_order WHERE is_deleted = 0 AND admin_hidden = 0 "
                        + "AND pay_status = 'PAID' AND DATE(pay_time) = CURDATE()", Double.class);
        Long totalTokenUsed = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(used_quota), 0) FROM user_quota", Long.class);
        return Map.of(
                "totalOrders", totalOrders == null ? 0 : totalOrders,
                "paidOrders", paidOrders == null ? 0 : paidOrders,
                "totalRevenue", totalRevenue == null ? 0 : totalRevenue,
                "todayOrders", todayOrders == null ? 0 : todayOrders,
                "todayRevenue", todayRevenue == null ? 0 : todayRevenue,
                "totalTokenUsed", totalTokenUsed == null ? 0 : totalTokenUsed
        );
    }
}
