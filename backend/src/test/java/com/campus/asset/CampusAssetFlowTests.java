package com.campus.asset;

import com.campus.asset.dto.BorrowApplyRequest;
import com.campus.asset.dto.BorrowApprovalRequest;
import com.campus.asset.dto.LoginRequest;
import com.campus.asset.dto.ReturnCheckRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.AssetRepository;
import com.campus.asset.repository.BorrowRepository;
import com.campus.asset.repository.NotificationRepository;
import com.campus.asset.service.AssetService;
import com.campus.asset.service.AuthService;
import com.campus.asset.service.BorrowService;
import com.campus.asset.util.MapValues;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CampusAssetFlowTests {
    @Autowired
    AuthService authService;
    @Autowired
    BorrowService borrowService;
    @Autowired
    AssetService assetService;
    @Autowired
    AssetRepository assetRepository;
    @Autowired
    BorrowRepository borrowRepository;
    @Autowired
    NotificationRepository notificationRepository;

    @Test
    void loginShouldRejectWrongPassword() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("admin", "wrong-password")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("用户名或密码错误");
    }

    @Test
    void approveBorrowShouldCreateRecordAndTimelineNotification() {
        Map<String, Object> student = user("student", "123456");
        Map<String, Object> manager = user("asset", "123456");

        Long applicationId = borrowService.apply(new BorrowApplyRequest(
                1L,
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(3),
                "课程展示借用"
        ), student);

        borrowService.approve(applicationId, new BorrowApprovalRequest("APPROVE", "同意借用"), manager);

        Map<String, Object> asset = assetRepository.findById(1L).orElseThrow();
        assertThat(asset.get("status")).isEqualTo("BORROWED");
        assertThat(borrowRepository.records(MapValues.number(student, "id"), true))
                .anyMatch(row -> applicationId.equals(MapValues.number(row, "applicationId"))
                        && "BORROWING".equals(row.get("returnStatus")));
        assertThat(notificationRepository.unreadCount(MapValues.number(student, "id"))).isGreaterThan(0);
    }

    @Test
    void damagedReturnShouldGenerateRepairingAsset() {
        Map<String, Object> manager = user("asset", "123456");

        borrowService.returnCheck(1L, new ReturnCheckRequest("DAMAGED", "接口松动"), manager);

        Map<String, Object> asset = assetRepository.findById(2L).orElseThrow();
        assertThat(asset.get("status")).isEqualTo("REPAIRING");
        assertThat(asset.get("repairCount")).isInstanceOf(Number.class);
    }

    @Test
    void qrCodeShouldFindAssetByQrOrAssetCode() {
        Map<String, Object> byQr = assetService.detailByQrCode(" QR-CA-EL-2024-001 ");
        Map<String, Object> byAssetCode = assetService.detailByQrCode("CA-EL-2024-001");

        assertThat(byQr.get("assetCode")).isEqualTo("CA-EL-2024-001");
        assertThat(byAssetCode.get("qrCode")).isEqualTo("QR-CA-EL-2024-001");
    }

    private Map<String, Object> user(String username, String password) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) authService.login(new LoginRequest(username, password)).get("user");
        return user;
    }
}
