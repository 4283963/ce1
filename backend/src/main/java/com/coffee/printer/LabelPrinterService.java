package com.coffee.printer;

import com.coffee.entity.CoffeeOrder;

public interface LabelPrinterService {

    boolean printOrderLabel(CoffeeOrder order);
}
