import { beforeEach, describe, expect, it } from 'vitest'
import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { store } from '@/app/store'
import { api } from '@/app/api'
import { userLoaded } from '@/features/auth/auth-slice'
import { SettingsPage } from '@/routes/admin/settings-page'
import { mockApi, renderWithProviders, requestsOf } from '@/test/utils'

const tables = [
  {
    id: 't1',
    label: 'M1',
    status: 'AVAILABLE',
    qrToken: 'tok-1',
    customerUrl: 'http://localhost:5173/r/r1/t/t1?token=tok-1',
    serviceChargePercent: null,
    effectiveServiceChargePercent: null,
  },
]

function backend(isDemo: boolean) {
  return mockApi({
    'GET /api/admin/restaurants': [
      {
        id: 'r1',
        name: 'Demo Restoran',
        subscriptionStatus: 'ACTIVE',
        subscriptionEndsOn: null,
        isDemo,
      },
    ],
    'GET /api/admin/restaurants/r1/tables': tables,
    'POST /api/admin/restaurants/r1/demo/reset': {
      menuItems: 11,
      tables: 11,
      reservations: 3,
      feedback: 2,
    },
  })
}

describe('DemoModeCard on Settings', () => {
  beforeEach(() => {
    store.dispatch(api.util.resetApiState())
    store.dispatch(
      userLoaded({ id: 'u1', email: 'm@demo.az', role: 'RESTO_MANAGER' }),
    )
  })

  it('is hidden for a restaurant that is not a demo', async () => {
    const fetchMock = backend(false)
    renderWithProviders(<SettingsPage />)

    await waitFor(() =>
      expect(requestsOf(fetchMock)).toContain('GET /api/admin/restaurants'),
    )
    expect(screen.queryByText('Demo rejimi')).not.toBeInTheDocument()
    expect(
      screen.queryByRole('button', { name: /Demonu sıfırla/ }),
    ).not.toBeInTheDocument()
  })

  it('shows the guest links and resets only after the confirmation', async () => {
    const fetchMock = backend(true)
    renderWithProviders(<SettingsPage />)

    expect(await screen.findByText('Demo rejimi')).toBeInTheDocument()
    expect(
      screen.getByText(`${window.location.origin}/r/r1/reserve`),
    ).toBeInTheDocument()
    expect(
      await screen.findByText('http://localhost:5173/r/r1/t/t1?token=tok-1'),
    ).toBeInTheDocument()

    await userEvent.click(
      screen.getByRole('button', { name: /Demonu sıfırla/ }),
    )
    const dialog = await screen.findByRole('dialog')
    expect(within(dialog).getByText('bütün qonaq rəyləri')).toBeInTheDocument()

    await userEvent.click(
      within(dialog).getByRole('button', { name: 'Ləğv et' }),
    )
    await waitFor(() =>
      expect(screen.queryByRole('dialog')).not.toBeInTheDocument(),
    )
    expect(requestsOf(fetchMock)).not.toContain(
      'POST /api/admin/restaurants/r1/demo/reset',
    )

    await userEvent.click(
      screen.getByRole('button', { name: /Demonu sıfırla/ }),
    )
    await userEvent.click(
      within(await screen.findByRole('dialog')).getByRole('button', {
        name: /Bəli, sıfırla/,
      }),
    )

    expect(
      await screen.findByText(
        'Demo sıfırlandı: menyuda 11 yemək, 11 masa, 3 rezervasiya, 2 rəy.',
      ),
    ).toBeInTheDocument()
    expect(
      requestsOf(fetchMock).filter(
        (r) => r === 'POST /api/admin/restaurants/r1/demo/reset',
      ),
    ).toHaveLength(1)
  })
})
