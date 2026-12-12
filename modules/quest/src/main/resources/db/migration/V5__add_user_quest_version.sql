ALTER TABLE public.user_quests
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
