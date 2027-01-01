CREATE TABLE public.request_media (
    media_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    request_id bigint NOT NULL,
    file_url varchar(500) NOT NULL,
    media_type public.media_type NOT NULL,
    created_at timestamp with time zone NOT NULL DEFAULT now(),

    CONSTRAINT request_media_request_id_fkey
        FOREIGN KEY (request_id)
        REFERENCES public.requests(request_id)
        ON DELETE CASCADE
);

CREATE INDEX idx_request_media_request
    ON public.request_media (request_id);