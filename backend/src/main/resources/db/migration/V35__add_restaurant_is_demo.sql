-- Demo restaurants: only the super admin switches this on. A demo restaurant's manager can reset
-- its operational data (bills, payments, reservations, feedback) and its menu back to the demo
-- set with one button; real restaurants can never be reset.
ALTER TABLE restaurants
  ADD COLUMN is_demo BOOLEAN NOT NULL DEFAULT FALSE;
