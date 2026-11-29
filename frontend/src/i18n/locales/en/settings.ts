import type { Messages } from '@/i18n/messages'
import type az from '../az/settings'

const en: Messages<typeof az> = {
  page: {
    title: 'Settings',
    description: "The restaurant's service charge, POS and payment settings",
    staffDescription: 'Your account password',
    noRestaurant: 'No restaurant has been assigned to your account yet.',
    loading: 'Loading',
    loadFailed: 'Could not load the settings.',
  },
  serviceCharge: {
    title: 'Service charge',
    description:
      "When on, every bill gets a service charge of this percentage of the items' total, shown as a separate line on the customer's receipt.",
    enabled: 'Apply a service charge',
    percent: 'Percentage (%)',
    percentInvalid: 'Enter a percentage between 0 and 100, for example 10',
  },
  pos: {
    title: 'POS system',
    description:
      "The restaurant's till software. With iiko, bills are read from it and closed there automatically after payment.",
    iiko: 'iiko',
    micros: 'Micros',
    custom: 'Custom',
    iikoApiLogin: 'iiko API login',
    organizationId: 'Organization ID',
    paymentTypeId: 'ID of the masapay payment type',
    uuidInvalid: 'Must be a UUID',
  },
  payriff: {
    title: 'Payriff',
    description:
      'The secret key is never shown in full, only its last 4 characters.',
    merchantId: 'Merchant ID',
    secretKey: 'Secret Key',
    managedByPlatform:
      'Payriff payment settings (Merchant ID, Secret Key) are managed by the masapay platform. If you need a change, contact us.',
  },
  secret: {
    setHint: '{{masked}} (type a new one to change it)',
    notSet: 'Not set',
  },
  form: {
    saving: 'Saving...',
    save: 'Save',
    saved: 'Saved',
    saveFailed: 'Could not save. Try again.',
  },
  password: {
    title: 'Change password',
    description:
      'Type your current password, then the new one twice. Use the new password the next time you sign in.',
    current: 'Current password',
    new: 'New password',
    repeat: 'New password (again)',
    mismatch: 'The passwords do not match.',
    wrongCurrent: 'The current password is wrong.',
    saving: 'Changing...',
    save: 'Change password',
    saved: 'The password has been changed.',
    failed: 'Could not change the password. Please try again.',
  },
  demo: {
    title: 'Demo mode',
    description:
      'This is a demo restaurant. Before a presentation, put everything back to a fresh demo state with one button and share the guest links.',
    reservationLink: 'Reservation link',
    tableLink: 'Table link ({{label}})',
    copyAria: 'Copy {{label}}',
    openAria: 'Open {{label}} in a new window',
    copied: 'Copied.',
    reset: 'Reset the demo',
    resetting: 'Resetting...',
    confirm: 'Yes, reset',
    cancel: 'Cancel',
    confirmTitle: 'Reset the demo?',
    confirmDescription:
      'This only affects this demo restaurant and cannot be undone.',
    deletedTitle: 'Deleted:',
    deleted: {
      reservations: 'all reservations and their pre-orders',
      feedback: 'all guest feedback',
      orders: 'all bills and orders',
      payments: 'all payments and tips',
      menu: 'the current menu (categories, dishes and their photos)',
    },
    createdTitle: 'Created again:',
    created: {
      menu: 'the demo menu: salads, hot dishes, desserts, drinks',
      tables: 'tables M1-M6 (1st floor) and cabins K1-K5 (2nd floor)',
      rules: 'reservation rules: on, 1 day ahead, no deposit',
      samples: '3 sample reservations for today and 2 sample feedback entries',
    },
    kept: 'Staff accounts and the QR codes of existing tables stay the same, so printed QR codes and links keep working.',
    done: 'The demo was reset: {{menuItems}} dishes, {{tables}} tables, {{reservations}} reservations, {{feedback}} feedback entries.',
    failed: 'Could not reset the demo. Please try again.',
  },
}

export default en
