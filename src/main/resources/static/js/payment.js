/**
 * 결제 처리 전용 모듈
 */
import { ApiService } from './api.js';

export const PaymentHandler = {
  async handlePayment(type, amount, method, username) {
    if (!username) {
      alert('로그인이 필요합니다.');
      window.location.href = '/oauth2/authorization/github';
      return;
    }

    try {
      let data;
      if (method === 'kakao') {
        data = await ApiService.prepareKakaoPay(type, amount, username);
      } else if (method === 'toss') {
        data = await ApiService.prepareTossPay(type, amount, username);
      }

      if (data && data.paymentUrl) {
        // 모달 닫기 (임시 처리)
        document.querySelector('.subscription-modal')?.remove();
        window.location.href = data.paymentUrl;
      }
    } catch (error) {
      console.error('❌ 결제 오류:', error);
      alert('결제 처리 중 오류가 발생했습니다: ' + error.message);
    }
  }
};
