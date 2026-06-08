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
let sseSource = null;
let audioContext = null;
let notificationShown = false;

document.addEventListener('DOMContentLoaded', function() {
    initMenuSelection();
    initPriceUpdate();
    initRemarkInput();
    initOrderButton();
    initBackButton();
    initNotificationClose();
});

function initAudioContext() {
    if (!audioContext) {
        try {
            audioContext = new (window.AudioContext || window.webkitAudioContext)();
        } catch (e) {
            console.warn('浏览器不支持 Web Audio API', e);
        }
    }
    if (audioContext && audioContext.state === 'suspended') {
        audioContext.resume();
    }
}

function playNotificationSound() {
    initAudioContext();
    if (!audioContext) return;

    try {
        const playBeep = (time, frequency, duration) => {
            const oscillator = audioContext.createOscillator();
            const gainNode = audioContext.createGain();

            oscillator.connect(gainNode);
            gainNode.connect(audioContext.destination);

            oscillator.type = 'sine';
            oscillator.frequency.value = frequency;

            gainNode.gain.setValueAtTime(0, time);
            gainNode.gain.linearRampToValueAtTime(0.4, time + 0.02);
            gainNode.gain.setValueAtTime(0.4, time + duration - 0.02);
            gainNode.gain.linearRampToValueAtTime(0, time + duration);

            oscillator.start(time);
            oscillator.stop(time + duration);
        };

        const now = audioContext.currentTime;
        playBeep(now, 1200, 0.15);
        playBeep(now + 0.25, 1200, 0.15);

        const oscillator3 = audioContext.createOscillator();
        const gainNode3 = audioContext.createGain();
        oscillator3.connect(gainNode3);
        gainNode3.connect(audioContext.destination);
        oscillator3.type = 'sine';
        oscillator3.frequency.setValueAtTime(880, now + 0.5);
        oscillator3.frequency.linearRampToValueAtTime(660, now + 0.8);
        gainNode3.gain.setValueAtTime(0, now + 0.5);
        gainNode3.gain.linearRampToValueAtTime(0.3, now + 0.52);
        gainNode3.gain.setValueAtTime(0.3, now + 0.78);
        gainNode3.gain.linearRampToValueAtTime(0, now + 0.8);
        oscillator3.start(now + 0.5);
        oscillator3.stop(now + 0.8);

    } catch (e) {
        console.error('播放提示音失败', e);
    }
}

function initNotificationClose() {
    const closeBtn = document.getElementById('notificationCloseBtn');
    const overlay = document.getElementById('notificationOverlay');

    closeBtn.addEventListener('click', function() {
        hideNotification();
    });

    overlay.addEventListener('click', function(e) {
        if (e.target === overlay) {
            hideNotification();
        }
    });
}

function showNotification(order) {
    if (notificationShown) return;
    notificationShown = true;

    const overlay = document.getElementById('notificationOverlay');
    document.getElementById('notifyPickupCode').textContent = order.pickupCode || order.pickup_code || '-';

    const coffeeType = order.coffeeType || order.coffee_type || '';
    document.getElementById('notifyCoffeeName').textContent = coffeeNames[coffeeType] || coffeeType || '';

    overlay.classList.remove('hidden');

    const modal = overlay.querySelector('.notification-modal');
    modal.classList.add('notification-flash');
    setTimeout(() => modal.classList.remove('notification-flash'), 1500);

    playNotificationSound();

    if (navigator.vibrate) {
        navigator.vibrate([200, 100, 200]);
    }
}

function hideNotification() {
    const overlay = document.getElementById('notificationOverlay');
    overlay.classList.add('hidden');
    notificationShown = false;
}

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
    orderBtn.addEventListener('click', function() {
        initAudioContext();
        submitOrder();
    });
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
            notificationShown = false;
            showResultPage();
            startStatusPolling();
            connectSSE(currentOrder.pickupCode);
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

function connectSSE(pickupCode) {
    disconnectSSE();

    try {
        const sseUrl = `${API_BASE}/notification/subscribe/${pickupCode}`;
        sseSource = new EventSource(sseUrl);

        sseSource.addEventListener('connected', function(e) {
            console.log('SSE 连接成功:', e.data);
        });

        sseSource.addEventListener('notification', function(e) {
            try {
                const notification = JSON.parse(e.data);
                console.log('收到通知:', notification);

                if (notification.type === 'ORDER_READY') {
                    handleOrderReady(notification);
                } else if (notification.type === 'ORDER_STARTED') {
                    handleOrderStarted(notification);
                }
            } catch (err) {
                console.error('解析通知失败:', err);
            }
        });

        sseSource.onerror = function(e) {
            console.warn('SSE 连接异常:', e);
            if (sseSource.readyState === EventSource.CLOSED) {
                console.log('SSE 连接已关闭');
            }
        };

        sseSource.onopen = function() {
            console.log('SSE 连接已打开');
        };

    } catch (e) {
        console.error('建立 SSE 连接失败:', e);
    }
}

function disconnectSSE() {
    if (sseSource) {
        sseSource.close();
        sseSource = null;
        console.log('SSE 连接已断开');
    }
}

function handleOrderStarted(notification) {
    if (!currentOrder) return;

    if (notification.pickupCode === currentOrder.pickupCode) {
        currentOrder.status = 'MAKING';
        updateStatusDisplay('MAKING');
        console.log('咖啡师开始制作啦！');
    }
}

function handleOrderReady(notification) {
    if (!currentOrder) return;

    if (notification.pickupCode === currentOrder.pickupCode) {
        currentOrder.status = 'COMPLETED';
        updateStatusDisplay('COMPLETED');

        clearInterval(statusTimer);
        statusTimer = null;

        showNotification(currentOrder);

        disconnectSSE();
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
        if (currentOrder.status === 'COMPLETED') return;

        try {
            const response = await fetch(`${API_BASE}/customer/orders/${currentOrder.pickupCode}`);
            const data = await response.json();

            if (data.code === 200) {
                currentOrder = data.data;
                updateStatusDisplay(currentOrder.status);

                if (currentOrder.status === 'COMPLETED' && !notificationShown) {
                    showNotification(currentOrder);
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

        disconnectSSE();

        currentOrder = null;
        notificationShown = false;

        document.getElementById('resultPage').classList.remove('active');
        document.getElementById('menuPage').classList.add('active');

        document.getElementById('remark').value = '';
    });
}
