ALTER TABLE callback_log
  ADD COLUMN message VARCHAR(500) NULL AFTER status;
