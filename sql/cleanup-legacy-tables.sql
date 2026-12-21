BEGIN;

SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '30s';

DO $$
BEGIN
    IF to_regclass('public.project_members') IS NOT NULL THEN
        LOCK TABLE public.projects_members, public.project_members IN ACCESS EXCLUSIVE MODE;

        INSERT INTO public.projects_members (project_id, members_id)
        SELECT project_id, user_id FROM public.project_members
        ON CONFLICT (project_id, members_id) DO NOTHING;

        IF EXISTS (
            SELECT project_id, user_id FROM public.project_members
            EXCEPT
            SELECT project_id, members_id FROM public.projects_members
        ) THEN
            RAISE EXCEPTION 'Some project memberships could not be copied';
        END IF;

        DROP TABLE public.project_members;
    END IF;

    IF to_regclass('public.omniroute_key_models') IS NOT NULL THEN
        LOCK TABLE public.omniroute_key_models IN ACCESS EXCLUSIVE MODE;

        IF EXISTS (SELECT 1 FROM public.omniroute_key_models) THEN
            RAISE EXCEPTION 'Legacy OmniRoute model table contains data';
        END IF;

        DROP TABLE public.omniroute_key_models;
    END IF;
END $$;

COMMIT;
