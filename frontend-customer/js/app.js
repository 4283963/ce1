const API_BASE = 'http://localhost:8080/api';

const coffeePrices = {
    AMERICANO: 22,
    LATTE: 28
};

const coffeeNames = {
    AMERICANO: '美式咖啡',
    LATTE: '拿铁咖啡'
};

const statusText = {
    PENDING: '排队中',
    MAKING: '制作中',
    COMPLETED: '已完成'
};

const statusClass = {
    PENDING: 'pending',
    MAKING: 'making',
    COMPLETED: 'completed'
};

let currentOrder = null;
let statusTimer = null;

document.addEventListener('DOMContentLoaded', function() {
    initMenuSelection();
    initPriceUpdate();
    initRemarkInput();
    initOrderButton();
    initBackButton();
});

function initRemarkInput() {
    const remarkInput = document.getElementById('remark');
    const charCountEl = document.getElementById('charCount');

    function updateCharCount() {
        const len = remarkInput.value.length;
        charCountEl.textContent = len;

        charCountEl.parentElement.classList.remove('warning', 'error');
        if (len >= 180) {
            charCountEl.parentElement.classList.add('error');
        } else if (len >= 150) {
            charCountEl.parentElement.classList.add('warning');
        }

        if (len > 200) {
            remarkInput.value = remarkInput.value.substring(0, 200);
            charCountEl.textContent = 200;
        }
    }

    remarkInput.addEventListener('input', updateCharCount);
    updateCharCount();
}

function initMenuSelection() {
    const coffeeItems = document.querySelectorAll('.coffee-item');
    coffeeItems.forEach(item => {
        item.addEventListener('click', function() {
            const type = this.dataset.type;
            const radio = document.querySelector(`input[value="${type}"]`);
            if (radio) radio.checked = true;

            coffeeItems.forEach(i => i.classList.remove('selected'));
            this.classList.add('selected');

            updateTotalPrice();
        });
    });

    document.querySelector('.coffee-item[data-type="AMERICANO"]').classList.add('selected');
}

function initPriceUpdate() {
    const icedCheckbox = document.getElementById('iced');
    const lessSugarCheckbox = document.getElementById('lessSugar');

    icedCheckbox.addEventListener('change', updateTotalPrice);
    lessSugarCheckbox.addEventListener('change', updateTotalPrice);
}

function updateTotalPrice() {
    const selectedType = document.querySelector('input[name="coffeeType"]:checked').value;
    let price = coffeePrices[selectedType];
    document.getElementById('totalPrice').textContent = '¥' + price;
}

function initOrderButton() {
    const orderBtn = document.getElementById('orderBtn');
    orderBtn.addEventListener('click', submitOrder);
}

async function submitOrder() {
    const orderBtn = document.getElementById('orderBtn');
    const coffeeType = document.querySelector('input[name="coffeeType"]:checked').value;
    const iced = document.getElementById('iced').checked;
    const lessSugar = document.getElementById('lessSugar').checked;
    const remark = document.getElementById('remark').value;

    orderBtn.classList.add('loading');
    orderBtn.textContent = '下单中...';

    try {
        const response = await fetch(`${API_BASE}/customer/orders`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                coffeeType: coffeeType,
                iced: iced,
                lessSugar: lessSugar,
                remark: remark
            })
        });

        const data = await response.json();

        if (data.code === 200) {
            currentOrder = data.data;
            showResultPage();
            startStatusPolling();
        } else {
            alert(data.message || '下单失败，请重试');
        }
    } catch (error) {
        console.error('下单失败:', error);
        alert('网络错误，请检查后端服务是否启动');
    } finally {
        orderBtn.classList.remove('loading');
        orderBtn.textContent = '立即下单';
    }
}

function showResultPage() {
    document.getElementById('menuPage').classList.remove('active');
    document.getElementById('resultPage').classList.add('active');

    const order = currentOrder;
    document.getElementById('pickupCode').textContent = order.pickupCode;
    document.getElementById('detailCoffee').textContent = coffeeNames[order.coffeeType];
    document.getElementById('detailTemp').textContent = order.iced ? '加冰' : '热饮';
    document.getElementById('detailSugar').textContent = order.lessSugar ? '少糖' : '正常糖';
    document.getElementById('detailPrice').textContent = '¥' + order.price;

    updateStatusDisplay(order.status);
}

function updateStatusDisplay(status) {
    const statusEl = document.getElementById('detailStatus');
    statusEl.textContent = statusText[status] || status;
    statusEl.className = 'status-badge ' + (statusClass[status] || '');
}

function startStatusPolling() {
    if (statusTimer) clearInterval(statusTimer);

    statusTimer = setInterval(async () => {
        if (!currentOrder) return;

        try {
            const response = await fetch(`${API_BASE}/customer/orders/${currentOrder.pickupCode}`);
            const data = await response.json();

            if (data.code === 200) {
                currentOrder = data.data;
                updateStatusDisplay(currentOrder.status);

                if (currentOrder.status === 'COMPLETED') {
                    clearInterval(statusTimer);
                }
            }
        } catch (error) {
            console.error('查询状态失败:', error);
        }
    }, 5000);
}

function initBackButton() {
    const backBtn = document.getElementById('backBtn');
    backBtn.addEventListener('click', function() {
        if (statusTimer) {
            clearInterval(statusTimer);
            statusTimer = null;
        }
        currentOrder = null;

        document.getElementById('resultPage').classList.remove('active');
        document.getElementById('menuPage').classList.add('active');

        document.getElementById('remark').value = '';
    });
}
