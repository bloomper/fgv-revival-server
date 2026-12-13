-- Closing also gives the revival's page in Spexipedia its premiere, venues and number of performances (step
-- PERFORMANCES), from the revival's shows.
ALTER TABLE sync_step DROP CHECK CK_SYNC_STEP_OPERATION;
ALTER TABLE sync_step ADD CONSTRAINT CK_SYNC_STEP_OPERATION CHECK (operation IN ('REVIVAL', 'PERFORMANCES', 'PARTICIPATION', 'TASK', 'ACTOR', 'PAYMENT'));
