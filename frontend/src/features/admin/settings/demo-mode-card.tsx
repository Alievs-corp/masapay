import { useState } from 'react'
import { Check, Copy, ExternalLink, RotateCcw } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { useRestaurantTablesQuery } from '@/features/admin/tables/tables-api'
import {
  type DemoResetSummary,
  useResetDemoMutation,
} from '@/features/admin/settings/demo-api'

/** The guest's reservation page of a restaurant (router: /r/:restaurantSlug/reserve). */
function reservationLink(restaurantId: string, origin: string): string {
  return `${origin}/r/${encodeURIComponent(restaurantId)}/reserve`
}

/**
 * "Demo mode" on Settings, only for a demo restaurant: the guest links to show
 * in a presentation, and one button that resets the restaurant to its demo
 * state after a confirmation.
 */
export function DemoModeCard({ restaurantId }: { restaurantId: string }) {
  const { t } = useTranslation('settings')
  const tables = useRestaurantTablesQuery(restaurantId)
  const [reset, resetState] = useResetDemoMutation()
  const [confirming, setConfirming] = useState(false)
  const [summary, setSummary] = useState<DemoResetSummary | null>(null)

  const table =
    tables.data?.find((candidate) => candidate.label === 'M1') ??
    tables.data?.[0]

  async function onConfirm() {
    try {
      setSummary(await reset(restaurantId).unwrap())
      setConfirming(false)
    } catch {
      // resetState.error is shown in the dialog.
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg">{t('demo.title')}</CardTitle>
        <CardDescription>{t('demo.description')}</CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        <div className="space-y-3">
          <GuestLink
            label={t('demo.reservationLink')}
            url={reservationLink(restaurantId, window.location.origin)}
          />
          {table && (
            <GuestLink
              label={t('demo.tableLink', { label: table.label })}
              url={table.customerUrl}
            />
          )}
        </div>

        <Button
          variant="destructive"
          onClick={() => {
            resetState.reset()
            setConfirming(true)
          }}
        >
          <RotateCcw aria-hidden />
          {t('demo.reset')}
        </Button>

        {summary && (
          <p
            role="status"
            className="rounded-lg border border-success bg-success/10 p-3 text-sm"
          >
            {t('demo.done', { ...summary })}
          </p>
        )}
      </CardContent>

      <Dialog
        open={confirming}
        onOpenChange={(open) => !open && setConfirming(false)}
      >
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>{t('demo.confirmTitle')}</DialogTitle>
            <DialogDescription>
              {t('demo.confirmDescription')}
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-3 text-sm">
            <div>
              <p className="font-medium">{t('demo.deletedTitle')}</p>
              <ul className="mt-1 list-disc space-y-0.5 pl-5 text-muted-foreground">
                <li>{t('demo.deleted.reservations')}</li>
                <li>{t('demo.deleted.feedback')}</li>
                <li>{t('demo.deleted.orders')}</li>
                <li>{t('demo.deleted.payments')}</li>
                <li>{t('demo.deleted.menu')}</li>
              </ul>
            </div>
            <div>
              <p className="font-medium">{t('demo.createdTitle')}</p>
              <ul className="mt-1 list-disc space-y-0.5 pl-5 text-muted-foreground">
                <li>{t('demo.created.menu')}</li>
                <li>{t('demo.created.tables')}</li>
                <li>{t('demo.created.rules')}</li>
                <li>{t('demo.created.samples')}</li>
              </ul>
            </div>
            <p className="text-muted-foreground">{t('demo.kept')}</p>
          </div>
          {resetState.isError && (
            <p className="text-sm text-destructive">{t('demo.failed')}</p>
          )}
          <DialogFooter className="gap-2">
            <Button
              type="button"
              variant="outline"
              onClick={() => setConfirming(false)}
            >
              {t('demo.cancel')}
            </Button>
            <Button
              type="button"
              variant="destructive"
              onClick={() => void onConfirm()}
              disabled={resetState.isLoading}
            >
              <RotateCcw aria-hidden />
              {resetState.isLoading ? t('demo.resetting') : t('demo.confirm')}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </Card>
  )
}

function GuestLink({ label, url }: { label: string; url: string }) {
  const { t } = useTranslation('settings')
  const [copied, setCopied] = useState(false)

  async function copy() {
    try {
      await navigator.clipboard.writeText(url)
      setCopied(true)
      window.setTimeout(() => setCopied(false), 2000)
    } catch {
      // No clipboard access (http, old browser): the link stays visible to copy by hand.
    }
  }

  return (
    <div className="space-y-1">
      <p className="text-sm font-medium">{label}</p>
      <div className="flex items-center gap-2">
        <code className="min-w-0 flex-1 truncate rounded-md border bg-muted px-2 py-1.5 text-xs">
          {url}
        </code>
        <Button
          type="button"
          variant="ghost"
          size="icon"
          onClick={() => void copy()}
          aria-label={t('demo.copyAria', { label })}
        >
          {copied ? <Check aria-hidden /> : <Copy aria-hidden />}
        </Button>
        <Button
          variant="ghost"
          size="icon"
          asChild
          aria-label={t('demo.openAria', { label })}
        >
          <a href={url} target="_blank" rel="noreferrer">
            <ExternalLink aria-hidden />
          </a>
        </Button>
      </div>
      {copied && (
        <p role="status" className="text-xs text-muted-foreground">
          {t('demo.copied')}
        </p>
      )}
    </div>
  )
}
