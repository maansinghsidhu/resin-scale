import os

translations = {
    'values': 'Subscriptions renew automatically unless canceled at least 24 hours before the end of the current period in Google Play Settings. Lifetime is a one-time purchase.',
    'values-es': 'Las suscripciones se renuevan automáticamente a menos que se cancelen al menos 24 horas antes del final del período actual en la Configuración de Google Play. De por vida es una compra única.',
    'values-pt-rBR': 'As assinaturas são renovadas automaticamente, a menos que sejam canceladas pelo menos 24 horas antes do final do período atual nas Configurações do Google Play. O acesso vitalício é uma compra única.',
    'values-fr': 'Les abonnements se renouvellent automatiquement sauf en cas d\'annulation au moins 24 heures avant la fin de la période en cours dans les paramètres Google Play. L\'achat à vie est un achat unique.',
    'values-de': 'Abonnements verlängern sich automatisch, sofern sie nicht mindestens 24 Stunden vor dem Ende des aktuellen Zeitraums in den Google Play-Einstellungen gekündigt werden. Lifetime ist ein einmaliger Kauf.',
    'values-it': 'Gli abbonamenti si rinnovano automaticamente se non vengono annullati almeno 24 ore prima della fine del periodo corrente nelle impostazioni di Google Play. La versione a vita è un acquisto una tantum.',
    'values-ja': 'Google Play の設定で現在の期間が終了する少なくとも 24 時間前までに解約されない限り、サブスクリプションは自動的に更新されます。ライフタイムは一度限りの購入です。',
    'values-ko': 'Google Play 설정에서 현재 기간이 종료되기 최소 24시간 전에 취소하지 않으면 구독이 자동으로 갱신됩니다. 평생 이용권은 일회성 구매입니다.',
    'values-zh-rCN': '订阅会自动续订，除非在当前周期结束前至少 24 小时在 Google Play 设置中取消。永久版是一次性购买。',
    'values-hi': 'Google Play सेटिंग्स में वर्तमान अवधि समाप्त होने से कम से कम 24 घंटे पहले रद्द न किए जाने पर सदस्यता स्वतः नवीनीकृत हो जाती है। आजीवन पास एक बार की खरीदारी है।',
    'values-in': 'Langganan diperpanjang secara otomatis kecuali dibatalkan setidaknya 24 jam sebelum akhir periode saat ini di Setelan Google Play. Seumur hidup adalah pembelian satu kali.',
    'values-tr': 'Abonelikler, Google Play Ayarları\'nda mevcut dönemin bitişinden en az 24 saat önce iptal edilmediği sürece otomatik olarak yenilenir. Ömür boyu sürüm tek seferlik bir satın almadır.',
    'values-ar': 'تلقائياً ما لم يتم إلغاؤها قبل 24 ساعة على الأقل من نهاية الفترة الحالية في إعدادات Google Play. الإصدار الدائم هو عملية شراء لمرة واحدة.'
}

base_dir = r'd:\App Factory\apps\resin-scale\app\src\main\res'

for folder, text in translations.items():
    p = os.path.join(base_dir, folder, 'strings.xml')
    if not os.path.exists(p):
        print(f'Missing: {p}')
        continue
    with open(p, 'r', encoding='utf-8') as f:
        content = f.read()
    
    if 'billing_subscription_disclosure' in content:
        print(f'{folder} already has disclosure')
        continue
        
    target = 'billing_subscribe_cta'
    idx = content.find(target)
    if idx == -1:
        print(f'ERROR: target not found in {folder}')
        continue
    
    end_tag = content.find('</string>', idx) + len('</string>')
    insertion = f'\n    <string name="billing_subscription_disclosure">{text}</string>'
    
    new_content = content[:end_tag] + insertion + content[end_tag:]
    with open(p, 'w', encoding='utf-8') as f:
        f.write(new_content)
    print(f'Successfully updated {folder}')
