package com.yunxi.ai.module.member;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MemberPackageRepository {

    private final JdbcTemplate jdbcTemplate;

    public MemberPackageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<MemberPackageResponse> findEnabledPackages(String packageType) {
        return jdbcTemplate.query(
                "SELECT id, package_type, name, description, price, original_price, generate_count, valid_days, gift_member_days, commission_rate, badge_text, right_badge_text " +
                        "FROM member_package WHERE enabled = 1 AND package_type = ? ORDER BY sort_order ASC, id ASC",
                (rs, rowNum) -> {
                    MemberPackageResponse item = new MemberPackageResponse();
                    item.setId(rs.getLong("id"));
                    item.setPackageType(rs.getString("package_type"));
                    item.setName(rs.getString("name"));
                    item.setDescription(rs.getString("description"));
                    item.setPrice(rs.getBigDecimal("price"));
                    item.setOriginalPrice(rs.getBigDecimal("original_price"));
                    item.setGenerateCount(rs.getInt("generate_count"));
                    item.setValidDays(rs.getInt("valid_days"));
                    item.setGiftMemberDays(rs.getObject("gift_member_days") == null ? null : rs.getInt("gift_member_days"));
                    item.setCommissionRate(rs.getBigDecimal("commission_rate"));
                    item.setBadgeText(rs.getString("badge_text"));
                    item.setRightBadgeText(rs.getString("right_badge_text"));
                    return item;
                },
                packageType
        );
    }

    public Optional<MemberPackageResponse> findEnabledPackage(Long packageId, String packageType) {
        List<MemberPackageResponse> packages = jdbcTemplate.query(
                "SELECT id, package_type, name, description, price, original_price, generate_count, valid_days, gift_member_days, commission_rate, badge_text, right_badge_text " +
                        "FROM member_package WHERE id = ? AND enabled = 1 AND package_type = ? LIMIT 1",
                (rs, rowNum) -> {
                    MemberPackageResponse item = new MemberPackageResponse();
                    item.setId(rs.getLong("id"));
                    item.setPackageType(rs.getString("package_type"));
                    item.setName(rs.getString("name"));
                    item.setDescription(rs.getString("description"));
                    item.setPrice(rs.getBigDecimal("price"));
                    item.setOriginalPrice(rs.getBigDecimal("original_price"));
                    item.setGenerateCount(rs.getInt("generate_count"));
                    item.setValidDays(rs.getInt("valid_days"));
                    item.setGiftMemberDays(rs.getObject("gift_member_days") == null ? null : rs.getInt("gift_member_days"));
                    item.setCommissionRate(rs.getBigDecimal("commission_rate"));
                    item.setBadgeText(rs.getString("badge_text"));
                    item.setRightBadgeText(rs.getString("right_badge_text"));
                    return item;
                },
                packageId,
                packageType
        );
        return packages.isEmpty() ? Optional.empty() : Optional.of(packages.get(0));
    }

    public Optional<Integer> findValidDaysById(Long packageId) {
        List<Integer> validDays = jdbcTemplate.query(
                "SELECT valid_days FROM member_package WHERE id = ? LIMIT 1",
                (rs, rowNum) -> rs.getInt("valid_days"),
                packageId
        );
        return validDays.isEmpty() ? Optional.empty() : Optional.of(validDays.get(0));
    }

    public Optional<MemberPackageResponse> findById(Long packageId) {
        List<MemberPackageResponse> packages = jdbcTemplate.query(
                "SELECT id, package_type, name, description, price, original_price, generate_count, valid_days, gift_member_days, commission_rate, badge_text, right_badge_text " +
                        "FROM member_package WHERE id = ? LIMIT 1",
                (rs, rowNum) -> {
                    MemberPackageResponse item = new MemberPackageResponse();
                    item.setId(rs.getLong("id"));
                    item.setPackageType(rs.getString("package_type"));
                    item.setName(rs.getString("name"));
                    item.setDescription(rs.getString("description"));
                    item.setPrice(rs.getBigDecimal("price"));
                    item.setOriginalPrice(rs.getBigDecimal("original_price"));
                    item.setGenerateCount(rs.getInt("generate_count"));
                    item.setValidDays(rs.getInt("valid_days"));
                    item.setGiftMemberDays(rs.getObject("gift_member_days") == null ? null : rs.getInt("gift_member_days"));
                    item.setCommissionRate(rs.getBigDecimal("commission_rate"));
                    item.setBadgeText(rs.getString("badge_text"));
                    item.setRightBadgeText(rs.getString("right_badge_text"));
                    return item;
                },
                packageId
        );
        return packages.isEmpty() ? Optional.empty() : Optional.of(packages.get(0));
    }
}
