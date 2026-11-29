// Azerbaijani texts of the "settings" namespace: the source the other languages follow.
export default {
  page: {
    title: 'Tənzimləmələr',
    description: 'Restoranın xidmət haqqı, POS və ödəniş ayarları',
    staffDescription: 'Hesabınızın şifrəsi',
    noRestaurant: 'Hesabınıza hələ restoran təyin olunmayıb.',
    loading: 'Yüklənir',
    loadFailed: 'Tənzimləmələri yükləmək alınmadı.',
  },
  serviceCharge: {
    title: 'Xidmət haqqı',
    description:
      'Aktivdirsə, hər hesaba məhsulların cəminin bu faizi qədər xidmət haqqı əlavə olunur və müştərinin çekində ayrıca sətir kimi görünür.',
    enabled: 'Xidmət haqqı tətbiq olunsun',
    percent: 'Faiz (%)',
    percentInvalid: '0 ilə 100 arasında bir faiz yazın, məsələn 10',
  },
  pos: {
    title: 'POS sistemi',
    description:
      'Restoranın kassa proqramı. iiko seçilərsə, hesablar ondan oxunur və ödənişdən sonra orada avtomatik bağlanır.',
    iiko: 'iiko',
    micros: 'Micros',
    custom: 'Custom',
    iikoApiLogin: 'iiko API login',
    organizationId: 'Organization ID',
    paymentTypeId: 'masapay ödəniş növünün ID-si',
    uuidInvalid: 'UUID formatında olmalıdır',
  },
  payriff: {
    title: 'Payriff',
    description:
      'Gizli açar heç vaxt tam göstərilmir, yalnız son 4 simvolu görünür.',
    merchantId: 'Merchant ID',
    secretKey: 'Secret Key',
    managedByPlatform:
      'Payriff ödəniş ayarları (Merchant ID, Secret Key) masapay platforması tərəfindən idarə olunur. Dəyişiklik lazımdırsa, bizimlə əlaqə saxlayın.',
  },
  secret: {
    setHint: '{{masked}} (dəyişmək üçün yenisini yazın)',
    notSet: 'Daxil edilməyib',
  },
  form: {
    saving: 'Yadda saxlanılır...',
    save: 'Yadda saxla',
    saved: 'Yadda saxlanıldı',
    saveFailed: 'Yadda saxlamaq alınmadı. Yenidən cəhd edin.',
  },
  password: {
    title: 'Şifrəni dəyiş',
    description:
      'Cari şifrənizi, sonra yeni şifrəni iki dəfə yazın. Növbəti girişdə yeni şifrə ilə daxil olun.',
    current: 'Cari şifrə',
    new: 'Yeni şifrə',
    repeat: 'Yeni şifrə (təkrar)',
    mismatch: 'Şifrələr eyni deyil.',
    wrongCurrent: 'Cari şifrə yanlışdır.',
    saving: 'Dəyişdirilir...',
    save: 'Şifrəni dəyiş',
    saved: 'Şifrə dəyişdirildi.',
    failed: 'Şifrəni dəyişmək alınmadı. Yenidən cəhd edin.',
  },
  demo: {
    title: 'Demo rejimi',
    description:
      'Bu demo restorandır. Təqdimatdan əvvəl bir düymə ilə hər şeyi təzə demo vəziyyətinə qaytarın və qonaq linklərini paylaşın.',
    reservationLink: 'Rezervasiya linki',
    tableLink: 'Masa linki ({{label}})',
    copyAria: '{{label}} kopyala',
    openAria: '{{label}} yeni pəncərədə aç',
    copied: 'Kopyalandı.',
    reset: 'Demonu sıfırla',
    resetting: 'Sıfırlanır...',
    confirm: 'Bəli, sıfırla',
    cancel: 'Ləğv et',
    confirmTitle: 'Demonu sıfırlamaq?',
    confirmDescription:
      'Bu əməliyyat yalnız bu demo restorana aiddir və geri qaytarılmır.',
    deletedTitle: 'Silinəcək:',
    deleted: {
      reservations: 'bütün rezervasiyalar və onların əvvəlcədən sifarişləri',
      feedback: 'bütün qonaq rəyləri',
      orders: 'bütün hesablar (adisyonlar) və sifarişlər',
      payments: 'bütün ödənişlər və bəxşişlər',
      menu: 'hazırkı menyu (kateqoriyalar, yeməklər və şəkilləri)',
    },
    createdTitle: 'Yenidən yaradılacaq:',
    created: {
      menu: 'demo menyu: salatlar, isti yeməklər, desertlər, içkilər',
      tables:
        'M1-M6 masaları (1-ci mərtəbə) və K1-K5 kabinetləri (2-ci mərtəbə)',
      rules: 'rezervasiya qaydaları: aktiv, 1 gün qabaqcadan, depozitsiz',
      samples: 'bu gün üçün 3 nümunə rezervasiya və 2 nümunə rəy',
    },
    kept: 'İşçi hesabları və mövcud masaların QR kodları dəyişmir, çap olunmuş QR kodlar və linklər işləməyə davam edir.',
    done: 'Demo sıfırlandı: menyuda {{menuItems}} yemək, {{tables}} masa, {{reservations}} rezervasiya, {{feedback}} rəy.',
    failed: 'Demonu sıfırlamaq alınmadı. Yenidən cəhd edin.',
  },
}
