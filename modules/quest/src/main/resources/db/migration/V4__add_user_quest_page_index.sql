CREATE INDEX ix_user_quests_user_started_id
    ON public.user_quests (user_id, started_at DESC, id DESC);
