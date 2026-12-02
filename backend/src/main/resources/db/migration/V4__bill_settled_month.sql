-- Latest month (its 1st) whose payment of this bill is already accounted for: paid by a statement row, or recorded
-- by the demo time travel. The time travel only records later months, so a bill added or moved after its due date
-- starts with the next period, and a bill that was edited after being paid is never paid twice.
-- NULL = unknown (rows from before this column): every month is still to record, as before.
ALTER TABLE recurring_bills
    ADD COLUMN last_settled_month DATE CHECK (EXTRACT(DAY FROM last_settled_month) = 1);
