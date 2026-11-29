import { api } from '@/app/api'

// Demo restaurants (is_demo, set by the super admin): one button wipes the
// restaurant's visits (reservations, feedback, orders, payments, tips) and
// rebuilds its demo menu, tables and sample data. Table ids and QR tokens stay
// the same, so printed QR codes and shared links keep working.

/** What the reset recreated. */
export interface DemoResetSummary {
  menuItems: number
  tables: number
  reservations: number
  feedback: number
}

// Same tag types the staff reservation screens use (staff-reservations-api.ts).
const withTags = api.enhanceEndpoints({
  addTagTypes: ['AdminReservations', 'AdminReservationFloor'],
})

export const demoApi = withTags.injectEndpoints({
  endpoints: (build) => ({
    resetDemo: build.mutation<DemoResetSummary, string>({
      query: (restaurantId) => ({
        url: `/admin/restaurants/${restaurantId}/demo/reset`,
        method: 'POST',
      }),
      // Everything the reset touched, so open staff screens refetch.
      invalidatesTags: (_r, error, restaurantId) =>
        error
          ? []
          : [
              { type: 'Menu', id: restaurantId },
              { type: 'Tables', id: restaurantId },
              { type: 'Floor', id: restaurantId },
              { type: 'Bills', id: restaurantId },
              { type: 'Kitchen', id: restaurantId },
              { type: 'Transactions', id: restaurantId },
              { type: 'AdminReservations', id: restaurantId },
              { type: 'AdminReservationFloor', id: restaurantId },
              { type: 'Settings', id: `reservation-rules-${restaurantId}` },
              'CustomerMenu',
              'TableOrder',
            ],
    }),
  }),
})

export const { useResetDemoMutation } = demoApi
