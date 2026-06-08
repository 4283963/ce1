package com.coffee.printer;

import com.coffee.entity.CoffeeOrder;
import com.coffee.util.CharacterSafeUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@ConditionalOnProperty(name = "printer.mock", havingValue = "true", matchIfMissing = true)
public class MockLabelPrinterServiceImpl implements LabelPrinterService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_REMARK_PRINT_LENGTH = 100;
    private static final Charset PRINTER_CHARSET = Charset.forName("GBK");

    @Override
    public boolean printOrderLabel(CoffeeOrder order) {
        if (order == null) {
            log.warn("打印订单为空，跳过打印");
            return false;
        }

        try {
            String labelContent = buildLabelContent(order);

            String safeContent = CharacterSafeUtil.safeConvert(labelContent, PRINTER_CHARSET);

            doPrint(safeContent);

            log.info("标签打印成功: orderNo={}, pickupCode={}", order.getOrderNo(), order.getPickupCode());
            return true;
        } catch (Exception e) {
            log.error("打印标签失败: orderNo={}", order.getOrderNo(), e);
            return false;
        }
    }

    private String buildLabelContent(CoffeeOrder order) {
        StringBuilder label = new StringBuilder();

        label.append("========== 咖啡标签 ==========\n");
        label.append("取餐码: ").append(safeText(order.getPickupCode())).append("\n");
        label.append("订单号: ").append(safeText(order.getOrderNo())).append("\n");
        label.append("-----------------------------\n");
        label.append("饮品: ").append(safeText(getCoffeeTypeName(order.getCoffeeType()))).append("\n");
        label.append("温度: ").append(order.getIced() ? "加冰" : "热饮").append("\n");
        label.append("糖度: ").append(order.getLessSugar() ? "少糖" : "正常糖").append("\n");

        if (order.getRemark() != null && !order.getRemark().trim().isEmpty()) {
            String safeRemark = safeRemarkForPrint(order.getRemark());
            if (!safeRemark.isEmpty()) {
                label.append("备注: ").append(safeRemark).append("\n");
            }
        }

        label.append("-----------------------------\n");
        label.append("下单时间: ").append(order.getCreatedAt().format(FORMATTER)).append("\n");
        label.append("=============================\n");

        return label.toString();
    }

    private String safeText(String text) {
        if (text == null) {
            return "";
        }
        return CharacterSafeUtil.sanitizeForPrinter(text);
    }

    private String safeRemarkForPrint(String remark) {
        if (remark == null || remark.isEmpty()) {
            return "";
        }

        String safe = CharacterSafeUtil.sanitizeForPrinter(remark);

        if (safe.length() > MAX_REMARK_PRINT_LENGTH) {
            safe = safe.substring(0, MAX_REMARK_PRINT_LENGTH) + "...";
        }

        return safe;
    }

    private void doPrint(String content) {
        try {
            byte[] printData = content.getBytes(PRINTER_CHARSET);

            log.info("【模拟打印标签】发送 {} 字节数据到打印机", printData.length);
            log.info("【标签内容】\n{}", content);

            simulatePrinterWork();

        } catch (Exception e) {
            log.error("打印机数据发送失败，尝试使用备用编码", e);

            try {
                byte[] fallbackData = content.getBytes(StandardCharsets.UTF_8);
                log.info("【备用编码打印】发送 {} 字节数据到打印机", fallbackData.length);
                log.info("【标签内容(UTF-8)】\n{}", content);
            } catch (Exception ex) {
                log.error("备用编码打印也失败", ex);
                throw new RuntimeException("打印机通信失败", ex);
            }
        }
    }

    private void simulatePrinterWork() {
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String getCoffeeTypeName(String coffeeType) {
        if (coffeeType == null) {
            return "未知饮品";
        }
        switch (coffeeType) {
            case "AMERICANO":
                return "美式咖啡";
            case "LATTE":
                return "拿铁咖啡";
            default:
                return coffeeType;
        }
    }
}
