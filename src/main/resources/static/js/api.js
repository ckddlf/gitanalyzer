/**
 * API 통신 전용 모듈
 */
export const ApiService = {
    /**
     * 현재 로그인한 사용자 정보 가져오기
     */
    async fetchUserInfo() {
        try {
            const response = await fetch('/api/user/me', { credentials: 'include' });
            if (!response.ok) return { authenticated: false };
            return await response.json();
        } catch (error) {
            console.error('❌ 사용자 정보 로드 실패:', error);
            return { authenticated: false };
        }
    },

    /**
     * 레포지토리 분석 요청
     */
    async analyzeRepository(repoUrl) {
        const response = await fetch('/api/analyze', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'include',
            body: JSON.stringify({ repositoryUrl: repoUrl })
        });
        
        if (!response.ok) {
            const errorData = await response.json();
            throw new Error(errorData.error || `분석 실패: ${response.status}`);
        }
        
        return await response.json();
    },

    /**
     * 카카오페이 결제 준비
     */
    async prepareKakaoPay(subscriptionType, amount, username) {
        const response = await fetch('/api/payment/kakao/prepare', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'include',
            body: JSON.stringify({ subscriptionType, amount, customerName: username })
        });

        if (!response.ok) {
            const error = await response.json();
            throw new Error(error.error || '카카오페이 결제 준비 실패');
        }

        return await response.json();
    },

    /**
     * 토스페이 결제 준비
     */
    async prepareTossPay(subscriptionType, amount, username) {
        const response = await fetch('/api/payment/toss/prepare', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'include',
            body: JSON.stringify({ subscriptionType, amount, customerName: username })
        });

        if (!response.ok) {
            const error = await response.json();
            throw new Error(error.error || '토스페이 결제 준비 실패');
        }

        return await response.json();
    }
};
