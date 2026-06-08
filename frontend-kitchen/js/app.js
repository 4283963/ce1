const API_BASE = 'http://localhost:8080/api';

const coffeeNames = {
    AMERICANO: '美式咖啡',
    LATTE: '拿铁咖啡'
};

let allOrders = [];
let refreshTimer = null;

document.addEventListener('DOMContentLoaded', function() {
    initTabs();
    initRefreshButton();
    loadOrders();
    startAutoRefresh();
});

function initTabs() {
    const tabBtns = document.querySelectorAll('.tab-btn');
    tabBtns.forEach(btn => {
        btn.addEventListener('click', function() {
            const tab = this.dataset.tab;

            tabBtns.forEach(b => b.classList.remove('active'));
            this.classList.add('active');

            document.getElementById('activeTab').classList.add('hidden');
            document.getElementById('allTab').classList.add('hidden');

            if (tab === 'active') {
                document.getElementById('activeTab').classList.remove('hidden');
            } else {
                document.getElementById('allTab').classList.remove('hidden');
                renderAllOrders();
            }
        });
    });
}

function initRefreshButton() {
    const btn = document.getElementById('refreshBtn');
    btn.addEventListener('click', function() {
        loadOrders();
        showToast('订单列表已刷新', 'success');
    });
}

function startAutoRefresh() {
    if (refreshTimer) clearInterval(refreshTimer);
    refreshTimer = setInterval(loadOrders, 10000);
}

async function loadOrders() {
    try {
        const response = await fetch(`${API_BASE}/kitchen/orders/all`);
        const data = await response.json();

        if (data.code === 200) {
            allOrders = data.data || [];
            updateStats();
            renderActiveOrders();
        } else {
            console.error('加载订单失败:', data.message);
        }
    } catch (error) {
        console.error('加载订单失败:', error);
    }
}

function updateStats() {
    const pending = allOrders.filter(o => o.status === 'PENDING').length;
    const making = allOrders.filter(o => o.status === 'MAKING').length;
    const completed = allOrders.filter(o => o.status === 'COMPLETED').length;

    document.getElementById('pendingCount').textContent = pending;
    document.getElementById('makingCount').textContent = making;
    document.getElementById('completedCount').textContent = completed;
    document.getElementById('pendingBadge').textContent = pending;
    document.getElementById('makingBadge').textContent = making;
}

function renderActiveOrders() {
    const pendingOrders = allOrders
        .filter(o => o.status === 'PENDING')
        .sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt));

    const makingOrders = allOrders
        .filter(o => o.status === 'MAKING')
        .sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt));

    const pendingList = document.getElementById('pendingList');
    const makingList = document.getElementById('makingList');

    if (pendingOrders.length === 0) {
        pendingList.innerHTML = '<div class="empty-state">暂无待制作订单</div>';
    } else {
        pendingList.innerHTML = pendingOrders.map(o => createOrderCard(o, 'pending')).join('');
    }

    if (makingOrders.length === 0) {
        makingList.innerHTML = '<div class="empty-state">暂无制作中订单</div>';
    } else {
        makingList.innerHTML = makingOrders.map(o => createOrderCard(o, 'making')).join('');
    }

    bindCardEvents();
}

function renderAllOrders() {
    const sortedOrders = [...allOrders].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    const allList = document.getElementById('allList');

    if (sortedOrders.length === 0) {
        allList.innerHTML = '<div class="empty-state">暂无订单</div>';
    } else {
        allList.innerHTML = sortedOrders.map(o => createOrderCard(o, o.status.toLowerCase())).join('');
    }

    bindCardEvents();
}

function createOrderCard(order, statusClass) {
    const icedTag = order.iced
        ? '<span class="tag iced">加冰</span>'
        : '<span class="tag hot">热饮</span>';

    const sugarTag = order.lessSugar
        ? '<span class="tag less-sugar">少糖</span>'
        : '<span class="tag sugar">正常糖</span>';

    const remarkHtml = order.remark
        ? `<div class="order-remark">📝 ${escapeHtml(order.remark)}</div>`
        : '';

    let actionBtn = '';
    if (order.status === 'PENDING') {
        actionBtn = `<button class="action-btn primary" data-action="start" data-id="${order.id}">开始制作</button>`;
    } else if (order.status === 'MAKING') {
        actionBtn = `<button class="action-btn success" data-action="complete" data-id="${order.id}">制作完成</button>`;
    }

    const timeStr = formatTime(order.createdAt);

    return `
        <div class="order-card ${statusClass}" data-id="${order.id}">
            <div class="order-header">
                <div class="pickup-code-large">${order.pickupCode}</div>
                <div class="order-no">${order.orderNo}</div>
            </div>
            <div class="order-info">
                <div class="info-row">
                    <span class="info-label">饮品</span>
                    <span class="info-value coffee-name">${coffeeNames[order.coffeeType] || order.coffeeType}</span>
                </div>
            </div>
            <div class="tags">
                ${icedTag}
                ${sugarTag}
            </div>
            ${remarkHtml}
            <div class="order-time">下单时间: ${timeStr}</div>
            <div class="order-actions">
                ${actionBtn}
            </div>
        </div>
    `;
}

function bindCardEvents() {
    document.querySelectorAll('[data-action="start"]').forEach(btn => {
        btn.addEventListener('click', function(e) {
            e.stopPropagation();
            const id = this.dataset.id;
            startMaking(id);
        });
    });

    document.querySelectorAll('[data-action="complete"]').forEach(btn => {
        btn.addEventListener('click', function(e) {
            e.stopPropagation();
            const id = this.dataset.id;
            completeOrder(id);
        });
    });
}

async function startMaking(orderId) {
    try {
        const response = await fetch(`${API_BASE}/kitchen/orders/${orderId}/start`, {
            method: 'PUT'
        });
        const data = await response.json();

        if (data.code === 200) {
            showToast('开始制作！', 'success');
            loadOrders();
        } else {
            showToast(data.message || '操作失败', 'error');
        }
    } catch (error) {
        console.error('开始制作失败:', error);
        showToast('网络错误，请重试', 'error');
    }
}

async function completeOrder(orderId) {
    try {
        const response = await fetch(`${API_BASE}/kitchen/orders/${orderId}/complete`, {
            method: 'PUT'
        });
        const data = await response.json();

        if (data.code === 200) {
            showToast('制作完成！', 'success');
            loadOrders();
        } else {
            showToast(data.message || '操作失败', 'error');
        }
    } catch (error) {
        console.error('完成订单失败:', error);
        showToast('网络错误，请重试', 'error');
    }
}

function formatTime(dateStr) {
    const date = new Date(dateStr);
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    const hours = String(date.getHours()).padStart(2, '0');
    const minutes = String(date.getMinutes()).padStart(2, '0');
    const seconds = String(date.getSeconds()).padStart(2, '0');
    return `${month}-${day} ${hours}:${minutes}:${seconds}`;
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

let toastTimer = null;

function showToast(message, type = 'success') {
    const toast = document.getElementById('toast');
    toast.textContent = message;
    toast.className = 'toast show ' + type;

    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
        toast.className = 'toast';
    }, 2500);
}
