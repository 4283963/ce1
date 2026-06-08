package com.coffee.printer;

import com.coffee.entity.CoffeeOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@ConditionalOnProperty(name = "printer.mock", havingValue = "true", matchIfMissing = true)
public class MockLabelPrinterServiceImpl implements LabelPrinterService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public boolean printOrderLabel(CoffeeOrder order) {
        try {
            StringBuilder label = new StringBuilder();
            label.append("========== 咖啡标签 ==========\n");
            label.append("取餐码: ").append(order.getPickupCode()).append("\n");
            label.append("订单号: ").append(order.getOrderNo()).append("\n");
            label.append("-----------------------------\n");
            label.append("饮品: ").append(getCoffeeTypeName(order.getCoffeeType())).append("\n");
            label.append("温度: ").append(order.getIced() ? "加冰" : "热饮").append("\n");
            label.append("糖度: ").append(order.getLessSugar() ? "少糖" : "正常糖").append("\n");
            if (order.getRemark() != null && !order.getRemark().isEmpty()) {
                label.append("备注: ").append(order.getRemark()).append("\n");
            }
            label.append("-----------------------------\n");
            label.append("下单时间: ").append(order.getCreatedAt().format(FORMATTER)).append("\n");
            label.append("=============================\n");

            log.info("【模拟打印标签】\n{}", label);
            return true;
        } catch (Exception e) {
            log.error("打印标签失败", e);
            return false;
        }
    }

    private String getCoffeeTypeName(String coffeeType) {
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
