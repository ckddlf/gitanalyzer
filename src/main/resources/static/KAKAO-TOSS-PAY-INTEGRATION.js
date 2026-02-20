// ========================================
// 카카오페이 + 토스페이 직접 연동
// 수수료 절감: Toss Payments 2.9% → 카카오페이 2.5% / 토스페이 2.0%
// ========================================

let currentUser = null;

// ========================================
// 사용자 정보 로드
// ========================================

async function loadUserInfo() {
    try {
        const response = await fetch('/api/user/me', {
            credentials: 'include'
        });
        
        const data = await response.json();
        
        if (data.authenticated) {
            currentUser = data;
            updateUserUI(data);
            console.log('✅ 사용자 정보 로드:', data);
        } else {
            currentUser = null;
            updateUserUI(null);
        }
    } catch (error) {
        console.error('❌ 사용자 정보 로드 실패:', error);
    }
}

function updateUserUI(user) {
    const headerRight = document.querySelector('.header-right');
    if (!headerRight) return;
    
    const existingWrapper = document.querySelector('.user-controls-wrapper');
    if (existingWrapper) {
        existingWrapper.remove();
    }
    
    if (!user) {
        const loginButton = document.createElement('a');
        loginButton.href = '/oauth2/authorization/github';
        loginButton.className = 'auth-button';
        loginButton.textContent = '🔐 GitHub 로그인';
        headerRight.appendChild(loginButton);
        return;
    }
    
    const authButton = createUserProfileCard(user);
    const upgradeButton = createUpgradeButton(user.subscriptionType);
    
    const wrapper = document.createElement('div');
    wrapper.className = 'user-controls-wrapper';
    wrapper.style.cssText = `
        display: flex;
        align-items: center;
        gap: 0.75rem;
        margin-left: auto;
    `;
    
    wrapper.appendChild(authButton);
    wrapper.appendChild(upgradeButton);
    headerRight.appendChild(wrapper);
}

function createUserProfileCard(user) {
    const card = document.createElement('div');
    card.className = 'user-profile-card';
    card.style.cssText = `
        display: flex;
        align-items: center;
        gap: 0.75rem;
        padding: 0.5rem 1rem;
        background: var(--bg-tertiary);
        border: 1px solid var(--border-color);
        border-radius: 12px;
        cursor: pointer;
        transition: all 0.3s;
    `;
    
    const avatar = document.createElement('div');
    avatar.style.cssText = `
        width: 32px;
        height: 32px;
        border-radius: 50%;
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        display: flex;
        align-items: center;
        justify-content: center;
        color: white;
        font-weight: 600;
        font-size: 1rem;
    `;
    avatar.textContent = user.username.charAt(0).toUpperCase();
    
    const userInfo = document.createElement('div');
    userInfo.style.cssText = `
        display: flex;
        flex-direction: column;
        gap: 0.125rem;
    `;
    
    const username = document.createElement('span');
    username.style.cssText = `
        font-size: 0.875rem;
        font-weight: 600;
        color: var(--text-primary);
    `;
    username.textContent = user.username;
    
    const subscriptionBadge = document.createElement('span');
    subscriptionBadge.style.cssText = `
        font-size: 0.75rem;
        color: var(--text-secondary);
    `;
    subscriptionBadge.textContent = getSubscriptionBadgeText(user.subscriptionType);
    
    userInfo.appendChild(username);
    userInfo.appendChild(subscriptionBadge);
    card.appendChild(avatar);
    card.appendChild(userInfo);
    
    return card;
}

function createUpgradeButton(subscriptionType) {
    const button = document.createElement('button');
    button.className = 'upgrade-button';
    button.style.cssText = `
        padding: 0.5rem 1rem;
        background: transparent;
        border: 1px solid var(--border-color);
        border-radius: 12px;
        color: var(--text-primary);
        font-weight: 600;
        font-size: 0.875rem;
        cursor: pointer;
        transition: all 0.3s;
    `;
    
    button.textContent = subscriptionType === 'FREE' ? '💳 업그레이드' : '💎 플랜 관리';
    button.addEventListener('click', () => showSubscriptionModal());
    
    return button;
}

function getSubscriptionBadgeText(type) {
    switch (type) {
        case 'MONTHLY': return '월 구독';
        case 'DAILY': return '24시간 패스';
        default: return 'Free';
    }
}

// ========================================
// 결제 프로세스
// ========================================

/**
 * 24시간 패스 구매 (결제 방법 선택)
 */
async function subscribe24Hours(method) {
    if (!currentUser) {
        alert('로그인이 필요합니다.');
        window.location.href = '/oauth2/authorization/github';
        return;
    }
    
    const amount = 2900;
    const subscriptionType = 'DAILY';
    
    try {
        if (method === 'kakao') {
            await payWithKakaoPay(subscriptionType, amount);
        } else if (method === 'toss') {
            await payWithTossPay(subscriptionType, amount);
        }
    } catch (error) {
        console.error('❌ 결제 오류:', error);
        alert('결제 처리 중 오류가 발생했습니다: ' + error.message);
    }
}

/**
 * 월 구독 구매 (결제 방법 선택)
 */
async function subscribeMonthly(method) {
    if (!currentUser) {
        alert('로그인이 필요합니다.');
        window.location.href = '/oauth2/authorization/github';
        return;
    }
    
    const amount = 9900;
    const subscriptionType = 'MONTHLY';
    
    try {
        if (method === 'kakao') {
            await payWithKakaoPay(subscriptionType, amount);
        } else if (method === 'toss') {
            await payWithTossPay(subscriptionType, amount);
        }
    } catch (error) {
        console.error('❌ 결제 오류:', error);
        alert('결제 처리 중 오류가 발생했습니다: ' + error.message);
    }
}

/**
 * 카카오페이 결제
 */
async function payWithKakaoPay(subscriptionType, amount) {
    console.log('💛 카카오페이 결제 시작');
    
    const response = await fetch('/api/payment/kakao/prepare', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        credentials: 'include',
        body: JSON.stringify({
            subscriptionType: subscriptionType,
            amount: amount,
            customerName: currentUser.username
        })
    });
    
    if (!response.ok) {
        const error = await response.json();
        throw new Error(error.error || '카카오페이 결제 준비 실패');
    }
    
    const data = await response.json();
    console.log('✅ 카카오페이 준비 완료:', data);
    
    // 모달 닫기
    document.querySelector('.subscription-modal')?.remove();
    
    // 카카오페이 결제 페이지로 이동
    window.location.href = data.paymentUrl;
}

/**
 * 토스페이 결제
 */
async function payWithTossPay(subscriptionType, amount) {
    console.log('💙 토스페이 결제 시작');
    
    const response = await fetch('/api/payment/toss/prepare', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        credentials: 'include',
        body: JSON.stringify({
            subscriptionType: subscriptionType,
            amount: amount,
            customerName: currentUser.username
        })
    });
    
    if (!response.ok) {
        const error = await response.json();
        throw new Error(error.error || '토스페이 결제 준비 실패');
    }
    
    const data = await response.json();
    console.log('✅ 토스페이 준비 완료:', data);
    
    // 모달 닫기
    document.querySelector('.subscription-modal')?.remove();
    
    // 토스페이 결제 페이지로 이동
    window.location.href = data.paymentUrl;
}

// ========================================
// 구독 모달
// ========================================

function showSubscriptionModal() {
    const modal = document.createElement('div');
    modal.className = 'subscription-modal';
    modal.innerHTML = `
        <div class="modal-overlay" onclick="this.parentElement.remove()"></div>
        <div class="modal-content">
            <h2 style="margin-bottom: 2rem; font-size: 2rem; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); -webkit-background-clip: text; -webkit-text-fill-color: transparent;">구독 플랜 선택</h2>
            
            <div class="subscription-plans">
                <div class="plan-card">
                    <h3>무료 플랜</h3>
                    <p class="price">₩0</p>
                    <ul>
                        <li>✓ 하루 1회 분석</li>
                        <li>✓ 기본 이력서 생성</li>
                        <li>✓ 기본 포트폴리오 생성</li>
                    </ul>
                    <button class="plan-button" onclick="this.closest('.subscription-modal').remove()">현재 플랜</button>
                </div>
                
                <div class="plan-card featured">
                    <span class="badge">인기</span>
                    <h3>24시간 패스</h3>
                    <p class="price">₩2,900 <span>/24시간</span></p>
                    <ul>
                        <li>✓ 24시간 무제한 분석</li>
                        <li>✓ 프리미엄 이력서 생성</li>
                        <li>✓ 상세 포트폴리오 생성</li>
                        <li>✓ 우선 지원</li>
                    </ul>
                    <div class="payment-methods">
                        <button class="payment-btn kakao" onclick="subscribe24Hours('kakao')">
                            💛 카카오페이로 결제
                        </button>
                        <button class="payment-btn toss" onclick="subscribe24Hours('toss')">
                            💙 토스페이로 결제
                        </button>
                    </div>
                </div>
                
                <div class="plan-card">
                    <span class="badge" style="background: linear-gradient(135deg, #ffd89b 0%, #19547b 100%);">최고</span>
                    <h3>월 구독</h3>
                    <p class="price">₩9,900 <span>/월</span></p>
                    <ul>
                        <li>✓ 무제한 분석</li>
                        <li>✓ 프리미엄 이력서 생성</li>
                        <li>✓ 상세 포트폴리오 생성</li>
                        <li>✓ 우선 지원</li>
                        <li>✓ 새 기능 조기 액세스</li>
                    </ul>
                    <div class="payment-methods">
                        <button class="payment-btn kakao" onclick="subscribeMonthly('kakao')">
                            💛 카카오페이로 결제
                        </button>
                        <button class="payment-btn toss" onclick="subscribeMonthly('toss')">
                            💙 토스페이로 결제
                        </button>
                    </div>
                </div>
            </div>
            
            <div style="text-align: center; margin-top: 2rem; padding: 1rem; background: rgba(99, 102, 241, 0.1); border-radius: 10px;">
                <p style="font-size: 0.9rem; color: var(--text-secondary); margin: 0;">
                    🔒 안전한 결제 - 카카오페이/토스페이 공식 API 사용<br>
                    💰 최저 수수료 - 직접 연동으로 비용 절감
                </p>
            </div>
            
            <button class="close-button" onclick="this.closest('.subscription-modal').remove()">닫기</button>
        </div>
    `;
    
    modal.style.cssText = `
        position: fixed;
        top: 0;
        left: 0;
        width: 100%;
        height: 100%;
        z-index: 2000;
        display: flex;
        align-items: center;
        justify-content: center;
    `;
    
    document.body.appendChild(modal);
    
    // 스타일 추가
    if (!document.getElementById('subscription-modal-styles')) {
        const style = document.createElement('style');
        style.id = 'subscription-modal-styles';
        style.textContent = `
            .modal-overlay {
                position: absolute;
                top: 0;
                left: 0;
                width: 100%;
                height: 100%;
                background: rgba(0, 0, 0, 0.8);
                backdrop-filter: blur(10px);
            }
            
            .modal-content {
                position: relative;
                background: var(--bg-secondary);
                border: 1px solid var(--border-color);
                border-radius: 20px;
                padding: 3rem;
                max-width: 1200px;
                max-height: 90vh;
                overflow-y: auto;
                box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
            }
            
            .subscription-plans {
                display: grid;
                grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
                gap: 2rem;
                margin-bottom: 2rem;
            }
            
            .plan-card {
                background: var(--bg-tertiary);
                border: 1px solid var(--border-color);
                border-radius: 15px;
                padding: 2rem;
                position: relative;
                transition: transform 0.3s, box-shadow 0.3s;
            }
            
            .plan-card:hover {
                transform: translateY(-5px);
                box-shadow: 0 10px 30px rgba(99, 102, 241, 0.3);
            }
            
            .plan-card.featured {
                border-color: var(--accent-primary);
                box-shadow: 0 0 30px rgba(99, 102, 241, 0.2);
            }
            
            .plan-card .badge {
                position: absolute;
                top: -10px;
                right: 20px;
                background: var(--accent-primary);
                color: white;
                padding: 0.25rem 0.75rem;
                border-radius: 20px;
                font-size: 0.75rem;
                font-weight: 600;
            }
            
            .plan-card h3 {
                font-size: 1.5rem;
                margin-bottom: 1rem;
            }
            
            .plan-card .price {
                font-size: 2.5rem;
                font-weight: 700;
                margin-bottom: 1.5rem;
                background: linear-gradient(135deg, var(--accent-primary), var(--accent-secondary));
                -webkit-background-clip: text;
                -webkit-text-fill-color: transparent;
            }
            
            .plan-card .price span {
                font-size: 1rem;
                color: var(--text-secondary);
            }
            
            .plan-card ul {
                list-style: none;
                margin-bottom: 2rem;
            }
            
            .plan-card ul li {
                padding: 0.5rem 0;
                color: var(--text-secondary);
            }
            
            .payment-methods {
                display: flex;
                flex-direction: column;
                gap: 0.5rem;
            }
            
            .payment-btn {
                width: 100%;
                padding: 1rem;
                border: none;
                border-radius: 10px;
                cursor: pointer;
                font-weight: 600;
                transition: all 0.3s;
                font-size: 0.9rem;
            }
            
            .payment-btn.kakao {
                background: #FEE500;
                color: #000000;
            }
            
            .payment-btn.kakao:hover {
                background: #FFEB00;
                transform: translateY(-2px);
                box-shadow: 0 5px 15px rgba(254, 229, 0, 0.4);
            }
            
            .payment-btn.toss {
                background: #0064FF;
                color: white;
            }
            
            .payment-btn.toss:hover {
                background: #0050CC;
                transform: translateY(-2px);
                box-shadow: 0 5px 15px rgba(0, 100, 255, 0.4);
            }
            
            .plan-button {
                width: 100%;
                padding: 1rem;
                border: 1px solid var(--border-color);
                background: transparent;
                color: var(--text-primary);
                border-radius: 10px;
                cursor: pointer;
                font-weight: 600;
                transition: all 0.3s;
            }
            
            .close-button {
                display: block;
                margin: 0 auto;
                padding: 0.75rem 2rem;
                background: transparent;
                border: 1px solid var(--border-color);
                color: var(--text-secondary);
                border-radius: 10px;
                cursor: pointer;
                transition: all 0.3s;
            }
            
            .close-button:hover {
                border-color: var(--accent-primary);
                color: var(--text-primary);
            }
        `;
        document.head.appendChild(style);
    }
}

// ========================================
// 초기화
// ========================================

window.addEventListener('DOMContentLoaded', async () => {
    console.log('🚀 애플리케이션 초기화');
    await loadUserInfo();
    console.log('✅ 초기화 완료');
});