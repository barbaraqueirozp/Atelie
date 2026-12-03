--
-- PostgreSQL database dump
--

\restrict 1LlBk3fKRFtWZy2cfzgUXuEkVD4YsslP19e9DD0NChvjnEGtRt5CbKXfjvtsKgM

-- Dumped from database version 18.6
-- Dumped by pg_dump version 19.0

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: atualizar_data_venda(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.atualizar_data_venda() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF NEW.status = 'vendida' AND OLD.status != 'vendida' THEN
        NEW.data_venda = CURRENT_TIMESTAMP;
    END IF;
    RETURN NEW;
END;
$$;


--
-- Name: atualizar_status_obra(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.atualizar_status_obra() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF NEW.status = 'finalizada' AND OLD.status != 'finalizada' THEN
        UPDATE public.obra_arte
        SET status = 'vendida'
        WHERE id_obra = NEW.id_obra;
    END IF;
    RETURN NEW;
END;
$$;


--
-- Name: validar_remetente_mensagem(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.validar_remetente_mensagem() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM public.conversa c
        WHERE c.id_conversa = NEW.id_conversa
          AND (
              c.id_usuario_1 = NEW.id_remetente
              OR c.id_usuario_2 = NEW.id_remetente
          )
    ) THEN
        RAISE EXCEPTION
            'O remetente nao participa desta conversa'
            USING ERRCODE = '23514';
    END IF;

    RETURN NEW;
END;
$$;


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: atelie; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.atelie (
    id_atelie integer NOT NULL,
    id_usuario integer NOT NULL,
    nome character varying(120) NOT NULL,
    especialidade character varying(20) NOT NULL,
    cep character varying(10) NOT NULL,
    logradouro character varying(150) NOT NULL,
    numero character varying(10) NOT NULL,
    complemento character varying(50),
    bairro character varying(100) NOT NULL,
    cidade character varying(100) NOT NULL,
    estado character varying(2) NOT NULL,
    latitude numeric(9,6),
    longitude numeric(9,6),
    aceita_visitas boolean DEFAULT true NOT NULL,
    data_cadastro timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    dias_atendimento character varying(20) DEFAULT '2,3,4,5,6'::character varying NOT NULL,
    hora_abertura time without time zone DEFAULT '10:00:00'::time without time zone NOT NULL,
    hora_fechamento time without time zone DEFAULT '18:00:00'::time without time zone NOT NULL,
    CONSTRAINT atelie_especialidade_check CHECK (((especialidade)::text = ANY ((ARRAY['Pintura'::character varying, 'Escultura'::character varying, 'Fotografia'::character varying, 'Digital'::character varying])::text[])))
);


--
-- Name: atelie_id_atelie_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.atelie ALTER COLUMN id_atelie ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.atelie_id_atelie_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: avaliacao; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.avaliacao (
    id_avaliacao integer NOT NULL,
    id_transacao integer NOT NULL,
    id_avaliador integer NOT NULL,
    id_avaliado integer NOT NULL,
    nota integer NOT NULL,
    comentario text,
    data_avaliacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT check_avaliacao_nota CHECK (((nota >= 1) AND (nota <= 5)))
);


--
-- Name: avaliacao_id_avaliacao_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.avaliacao_id_avaliacao_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: avaliacao_id_avaliacao_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.avaliacao_id_avaliacao_seq OWNED BY public.avaliacao.id_avaliacao;


--
-- Name: conversa; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.conversa (
    id_conversa integer NOT NULL,
    id_usuario_1 integer NOT NULL,
    id_usuario_2 integer NOT NULL,
    data_criacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT ck_conversa_participantes CHECK ((id_usuario_1 < id_usuario_2))
);


--
-- Name: conversa_id_conversa_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.conversa ALTER COLUMN id_conversa ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.conversa_id_conversa_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: favorito; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.favorito (
    id_usuario integer NOT NULL,
    id_obra integer NOT NULL,
    data_criacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: imagem_obra; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.imagem_obra (
    id_imagem integer NOT NULL,
    id_obra integer NOT NULL,
    url_imagem character varying(500) NOT NULL,
    ordem integer DEFAULT 0,
    eh_capa boolean DEFAULT false
);


--
-- Name: imagem_obra_id_imagem_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.imagem_obra_id_imagem_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: imagem_obra_id_imagem_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.imagem_obra_id_imagem_seq OWNED BY public.imagem_obra.id_imagem;


--
-- Name: localizacao_entrega; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.localizacao_entrega (
    id_localizacao integer NOT NULL,
    id_transacao integer NOT NULL,
    latitude numeric(10,8),
    longitude numeric(11,8),
    endereco_completo text NOT NULL,
    ponto_referencia character varying(200),
    data_criacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    data_confirmacao_entrega timestamp without time zone,
    status character varying(20) DEFAULT 'gerada'::character varying,
    CONSTRAINT check_localizacao_status CHECK (((status)::text = ANY ((ARRAY['gerada'::character varying, 'confirmada'::character varying, 'entregue'::character varying])::text[])))
);


--
-- Name: localizacao_entrega_id_localizacao_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.localizacao_entrega_id_localizacao_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: localizacao_entrega_id_localizacao_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.localizacao_entrega_id_localizacao_seq OWNED BY public.localizacao_entrega.id_localizacao;


--
-- Name: mensagem; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.mensagem (
    id_mensagem integer NOT NULL,
    id_conversa integer NOT NULL,
    id_remetente integer NOT NULL,
    texto character varying(2000) NOT NULL,
    data_envio timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    lida boolean DEFAULT false NOT NULL,
    data_leitura timestamp without time zone,
    CONSTRAINT ck_mensagem_leitura CHECK ((((lida = false) AND (data_leitura IS NULL)) OR ((lida = true) AND (data_leitura IS NOT NULL)))),
    CONSTRAINT ck_mensagem_texto CHECK ((char_length(btrim((texto)::text)) > 0))
);


--
-- Name: mensagem_id_mensagem_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.mensagem ALTER COLUMN id_mensagem ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.mensagem_id_mensagem_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: notificacao; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notificacao (
    id_notificacao integer NOT NULL,
    id_usuario integer NOT NULL,
    tipo character varying(50) NOT NULL,
    titulo character varying(150) NOT NULL,
    mensagem text NOT NULL,
    id_referencia integer,
    lida boolean DEFAULT false NOT NULL,
    data_criacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    data_leitura timestamp without time zone
);


--
-- Name: notificacao_id_notificacao_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.notificacao_id_notificacao_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: notificacao_id_notificacao_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.notificacao_id_notificacao_seq OWNED BY public.notificacao.id_notificacao;


--
-- Name: obra_arte; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.obra_arte (
    id_obra integer NOT NULL,
    id_vendedor integer NOT NULL,
    titulo character varying(200) NOT NULL,
    descricao text,
    tecnica character varying(100),
    dimensoes character varying(50),
    ano_criacao integer,
    preco numeric(10,2) NOT NULL,
    status character varying(20) DEFAULT 'em_analise'::character varying,
    data_cadastro timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    data_venda timestamp without time zone,
    visualizacoes integer DEFAULT 0,
    CONSTRAINT check_obra_preco CHECK ((preco >= (0)::numeric)),
    CONSTRAINT check_obra_status CHECK (((status)::text = ANY ((ARRAY['disponivel'::character varying, 'vendida'::character varying, 'reservada'::character varying, 'em_analise'::character varying, 'excluida'::character varying])::text[])))
);


--
-- Name: obra_arte_id_obra_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.obra_arte_id_obra_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: obra_arte_id_obra_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.obra_arte_id_obra_seq OWNED BY public.obra_arte.id_obra;


--
-- Name: recuperacao_senha; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.recuperacao_senha (
    id_usuario integer NOT NULL,
    codigo_hash character(64) NOT NULL,
    salt bytea NOT NULL,
    expira_em timestamp without time zone NOT NULL
);


--
-- Name: transacao; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transacao (
    id_transacao integer NOT NULL,
    id_obra integer NOT NULL,
    id_comprador integer NOT NULL,
    id_vendedor integer NOT NULL,
    valor numeric(10,2) NOT NULL,
    status character varying(20) DEFAULT 'pendente'::character varying,
    data_transacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    data_finalizacao timestamp without time zone,
    forma_pagamento character varying(50),
    pagamento_simulado boolean DEFAULT false NOT NULL,
    tipo_recebimento character varying(20),
    CONSTRAINT check_tipo_recebimento CHECK (((tipo_recebimento)::text = ANY ((ARRAY['entrega'::character varying, 'retirada'::character varying])::text[]))),
    CONSTRAINT check_transacao_participantes CHECK ((id_comprador <> id_vendedor)),
    CONSTRAINT check_transacao_status CHECK (((status)::text = ANY ((ARRAY['pendente'::character varying, 'aprovada'::character varying, 'finalizada'::character varying, 'cancelada'::character varying])::text[]))),
    CONSTRAINT check_transacao_valor CHECK ((valor >= (0)::numeric))
);


--
-- Name: transacao_id_transacao_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transacao_id_transacao_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transacao_id_transacao_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transacao_id_transacao_seq OWNED BY public.transacao.id_transacao;


--
-- Name: usuario; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.usuario (
    id_usuario integer NOT NULL,
    cpf character varying(14) NOT NULL,
    senha character varying(255) NOT NULL,
    nome_completo character varying(200) NOT NULL,
    email character varying(100),
    telefone character varying(20),
    logradouro character varying(150) NOT NULL,
    numero character varying(10) NOT NULL,
    complemento character varying(50),
    bairro character varying(100) NOT NULL,
    cidade character varying(100) NOT NULL,
    estado character varying(2) NOT NULL,
    cep character varying(10) NOT NULL,
    data_cadastro timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    ultimo_login timestamp without time zone,
    status character varying(10) DEFAULT 'ativo'::character varying,
    data_nascimento date,
    tipo_conta character varying(10) DEFAULT 'comprador'::character varying NOT NULL,
    CONSTRAINT usuario_status_check CHECK (((status)::text = ANY ((ARRAY['ativo'::character varying, 'inativo'::character varying, 'bloqueado'::character varying])::text[]))),
    CONSTRAINT usuario_tipo_conta_check CHECK (((tipo_conta)::text = ANY ((ARRAY['comprador'::character varying, 'vendedor'::character varying])::text[])))
);


--
-- Name: usuario_id_usuario_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.usuario ALTER COLUMN id_usuario ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.usuario_id_usuario_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: visita; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.visita (
    id_visita integer NOT NULL,
    id_atelie integer NOT NULL,
    id_visitante integer NOT NULL,
    data_hora timestamp without time zone NOT NULL,
    status character varying(12) DEFAULT 'pendente'::character varying NOT NULL,
    data_criacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT visita_status_check CHECK (((status)::text = ANY ((ARRAY['pendente'::character varying, 'confirmada'::character varying, 'recusada'::character varying, 'cancelada'::character varying])::text[])))
);


--
-- Name: visita_id_visita_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.visita ALTER COLUMN id_visita ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.visita_id_visita_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: vw_avaliacoes_usuario; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.vw_avaliacoes_usuario AS
 SELECT u.id_usuario,
    u.nome_completo,
    u.cpf,
    count(a.id_avaliacao) AS total_avaliacoes,
    COALESCE(round(avg(a.nota), 2), (0)::numeric) AS media_nota,
    count(
        CASE
            WHEN (a.nota >= 4) THEN 1
            ELSE NULL::integer
        END) AS avaliacoes_positivas,
    count(
        CASE
            WHEN (a.nota <= 2) THEN 1
            ELSE NULL::integer
        END) AS avaliacoes_negativas,
    count(
        CASE
            WHEN (a.nota = 5) THEN 1
            ELSE NULL::integer
        END) AS avaliacoes_5_estrelas
   FROM (public.usuario u
     LEFT JOIN public.avaliacao a ON ((u.id_usuario = a.id_avaliado)))
  GROUP BY u.id_usuario, u.nome_completo, u.cpf
  ORDER BY COALESCE(round(avg(a.nota), 2), (0)::numeric) DESC;


--
-- Name: vw_estatisticas_vendedor; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.vw_estatisticas_vendedor AS
 SELECT u.id_usuario,
    u.nome_completo,
    count(o.id_obra) AS total_obras,
    sum(
        CASE
            WHEN ((o.status)::text = 'disponivel'::text) THEN 1
            ELSE 0
        END) AS obras_disponiveis,
    sum(
        CASE
            WHEN ((o.status)::text = 'vendida'::text) THEN 1
            ELSE 0
        END) AS obras_vendidas,
    COALESCE(sum(
        CASE
            WHEN ((o.status)::text = 'vendida'::text) THEN o.preco
            ELSE (0)::numeric
        END), (0)::numeric) AS total_vendas,
    COALESCE(avg(o.preco), (0)::numeric) AS preco_medio_obras
   FROM (public.usuario u
     LEFT JOIN public.obra_arte o ON ((u.id_usuario = o.id_vendedor)))
  GROUP BY u.id_usuario, u.nome_completo
  ORDER BY COALESCE(sum(
        CASE
            WHEN ((o.status)::text = 'vendida'::text) THEN o.preco
            ELSE (0)::numeric
        END), (0)::numeric) DESC;


--
-- Name: vw_obras_disponiveis; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.vw_obras_disponiveis AS
 SELECT o.id_obra,
    o.titulo,
    o.descricao,
    o.tecnica,
    o.dimensoes,
    o.preco,
    o.data_cadastro,
    o.visualizacoes,
    u.id_usuario AS id_vendedor,
    u.nome_completo AS nome_vendedor,
    u.cidade,
    u.estado,
    ( SELECT i.url_imagem
           FROM public.imagem_obra i
          WHERE ((i.id_obra = o.id_obra) AND (i.eh_capa = true))
         LIMIT 1) AS imagem_capa,
    o.status
   FROM (public.obra_arte o
     JOIN public.usuario u ON ((o.id_vendedor = u.id_usuario)))
  WHERE ((o.status)::text = 'disponivel'::text)
  ORDER BY o.data_cadastro DESC;


--
-- Name: vw_transacoes_detalhadas; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.vw_transacoes_detalhadas AS
 SELECT t.id_transacao,
    t.valor,
    t.status AS status_transacao,
    t.data_transacao,
    t.data_finalizacao,
    t.forma_pagamento,
    o.id_obra,
    o.titulo AS obra_titulo,
    o.preco AS obra_preco_venda,
    c.id_usuario AS comprador_id,
    c.nome_completo AS comprador_nome,
    c.cpf AS comprador_cpf,
    v.id_usuario AS vendedor_id,
    v.nome_completo AS vendedor_nome,
    v.cpf AS vendedor_cpf,
    l.id_localizacao,
    l.latitude,
    l.longitude,
    l.endereco_completo AS endereco_entrega,
    l.ponto_referencia,
    l.status AS status_entrega,
    l.data_criacao AS data_criacao_entrega
   FROM ((((public.transacao t
     JOIN public.obra_arte o ON ((t.id_obra = o.id_obra)))
     JOIN public.usuario c ON ((t.id_comprador = c.id_usuario)))
     JOIN public.usuario v ON ((t.id_vendedor = v.id_usuario)))
     LEFT JOIN public.localizacao_entrega l ON ((t.id_transacao = l.id_transacao)))
  ORDER BY t.data_transacao DESC;


--
-- Name: avaliacao id_avaliacao; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avaliacao ALTER COLUMN id_avaliacao SET DEFAULT nextval('public.avaliacao_id_avaliacao_seq'::regclass);


--
-- Name: imagem_obra id_imagem; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.imagem_obra ALTER COLUMN id_imagem SET DEFAULT nextval('public.imagem_obra_id_imagem_seq'::regclass);


--
-- Name: localizacao_entrega id_localizacao; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.localizacao_entrega ALTER COLUMN id_localizacao SET DEFAULT nextval('public.localizacao_entrega_id_localizacao_seq'::regclass);


--
-- Name: notificacao id_notificacao; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificacao ALTER COLUMN id_notificacao SET DEFAULT nextval('public.notificacao_id_notificacao_seq'::regclass);


--
-- Name: obra_arte id_obra; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.obra_arte ALTER COLUMN id_obra SET DEFAULT nextval('public.obra_arte_id_obra_seq'::regclass);


--
-- Name: transacao id_transacao; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacao ALTER COLUMN id_transacao SET DEFAULT nextval('public.transacao_id_transacao_seq'::regclass);


--
-- Name: atelie atelie_id_usuario_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.atelie
    ADD CONSTRAINT atelie_id_usuario_key UNIQUE (id_usuario);


--
-- Name: atelie atelie_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.atelie
    ADD CONSTRAINT atelie_pkey PRIMARY KEY (id_atelie);


--
-- Name: avaliacao avaliacao_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avaliacao
    ADD CONSTRAINT avaliacao_pkey PRIMARY KEY (id_avaliacao);


--
-- Name: conversa conversa_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversa
    ADD CONSTRAINT conversa_pkey PRIMARY KEY (id_conversa);


--
-- Name: favorito favorito_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.favorito
    ADD CONSTRAINT favorito_pkey PRIMARY KEY (id_usuario, id_obra);


--
-- Name: imagem_obra imagem_obra_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.imagem_obra
    ADD CONSTRAINT imagem_obra_pkey PRIMARY KEY (id_imagem);


--
-- Name: localizacao_entrega localizacao_entrega_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.localizacao_entrega
    ADD CONSTRAINT localizacao_entrega_pkey PRIMARY KEY (id_localizacao);


--
-- Name: mensagem mensagem_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.mensagem
    ADD CONSTRAINT mensagem_pkey PRIMARY KEY (id_mensagem);


--
-- Name: notificacao notificacao_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificacao
    ADD CONSTRAINT notificacao_pkey PRIMARY KEY (id_notificacao);


--
-- Name: obra_arte obra_arte_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.obra_arte
    ADD CONSTRAINT obra_arte_pkey PRIMARY KEY (id_obra);


--
-- Name: recuperacao_senha recuperacao_senha_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.recuperacao_senha
    ADD CONSTRAINT recuperacao_senha_pkey PRIMARY KEY (id_usuario);


--
-- Name: transacao transacao_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacao
    ADD CONSTRAINT transacao_pkey PRIMARY KEY (id_transacao);


--
-- Name: conversa uq_conversa_participantes; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversa
    ADD CONSTRAINT uq_conversa_participantes UNIQUE (id_usuario_1, id_usuario_2);


--
-- Name: usuario usuario_cpf_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.usuario
    ADD CONSTRAINT usuario_cpf_key UNIQUE (cpf);


--
-- Name: usuario usuario_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.usuario
    ADD CONSTRAINT usuario_pkey PRIMARY KEY (id_usuario);


--
-- Name: visita visita_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visita
    ADD CONSTRAINT visita_pkey PRIMARY KEY (id_visita);


--
-- Name: idx_conversa_usuario_1; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_conversa_usuario_1 ON public.conversa USING btree (id_usuario_1);


--
-- Name: idx_conversa_usuario_2; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_conversa_usuario_2 ON public.conversa USING btree (id_usuario_2);


--
-- Name: idx_favorito_obra; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_favorito_obra ON public.favorito USING btree (id_obra);


--
-- Name: idx_mensagem_conversa; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_mensagem_conversa ON public.mensagem USING btree (id_conversa, id_mensagem DESC);


--
-- Name: idx_mensagem_nao_lida; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_mensagem_nao_lida ON public.mensagem USING btree (id_conversa, id_remetente) WHERE (lida = false);


--
-- Name: idx_notificacao_nao_lida; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notificacao_nao_lida ON public.notificacao USING btree (id_usuario) WHERE (lida = false);


--
-- Name: idx_notificacao_usuario_data; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notificacao_usuario_data ON public.notificacao USING btree (id_usuario, data_criacao DESC);


--
-- Name: idx_transacao_comprador; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transacao_comprador ON public.transacao USING btree (id_comprador, data_transacao DESC);


--
-- Name: idx_transacao_vendedor; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transacao_vendedor ON public.transacao USING btree (id_vendedor, data_transacao DESC);


--
-- Name: uq_localizacao_transacao; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_localizacao_transacao ON public.localizacao_entrega USING btree (id_transacao);


--
-- Name: uq_transacao_obra_ativa; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transacao_obra_ativa ON public.transacao USING btree (id_obra) WHERE ((status)::text IS DISTINCT FROM 'cancelada'::text);


--
-- Name: uq_visita_horario_ativo; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_visita_horario_ativo ON public.visita USING btree (id_atelie, data_hora) WHERE ((status)::text = ANY ((ARRAY['pendente'::character varying, 'confirmada'::character varying])::text[]));


--
-- Name: mensagem trg_validar_remetente_mensagem; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_validar_remetente_mensagem BEFORE INSERT OR UPDATE OF id_conversa, id_remetente ON public.mensagem FOR EACH ROW EXECUTE FUNCTION public.validar_remetente_mensagem();


--
-- Name: transacao trigger_atualizar_status_obra; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trigger_atualizar_status_obra AFTER UPDATE OF status ON public.transacao FOR EACH ROW WHEN (((new.status)::text = 'finalizada'::text)) EXECUTE FUNCTION public.atualizar_status_obra();


--
-- Name: obra_arte trigger_atualizar_venda; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trigger_atualizar_venda BEFORE UPDATE OF status ON public.obra_arte FOR EACH ROW WHEN (((new.status)::text = 'vendida'::text)) EXECUTE FUNCTION public.atualizar_data_venda();


--
-- Name: atelie atelie_id_usuario_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.atelie
    ADD CONSTRAINT atelie_id_usuario_fkey FOREIGN KEY (id_usuario) REFERENCES public.usuario(id_usuario) ON DELETE CASCADE;


--
-- Name: conversa conversa_id_usuario_1_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversa
    ADD CONSTRAINT conversa_id_usuario_1_fkey FOREIGN KEY (id_usuario_1) REFERENCES public.usuario(id_usuario);


--
-- Name: conversa conversa_id_usuario_2_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversa
    ADD CONSTRAINT conversa_id_usuario_2_fkey FOREIGN KEY (id_usuario_2) REFERENCES public.usuario(id_usuario);


--
-- Name: favorito favorito_obra_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.favorito
    ADD CONSTRAINT favorito_obra_fkey FOREIGN KEY (id_obra) REFERENCES public.obra_arte(id_obra) ON DELETE CASCADE;


--
-- Name: favorito favorito_usuario_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.favorito
    ADD CONSTRAINT favorito_usuario_fkey FOREIGN KEY (id_usuario) REFERENCES public.usuario(id_usuario) ON DELETE CASCADE;


--
-- Name: avaliacao fk_avaliacao_avaliado; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avaliacao
    ADD CONSTRAINT fk_avaliacao_avaliado FOREIGN KEY (id_avaliado) REFERENCES public.usuario(id_usuario);


--
-- Name: avaliacao fk_avaliacao_avaliador; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avaliacao
    ADD CONSTRAINT fk_avaliacao_avaliador FOREIGN KEY (id_avaliador) REFERENCES public.usuario(id_usuario);


--
-- Name: avaliacao fk_avaliacao_transacao; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avaliacao
    ADD CONSTRAINT fk_avaliacao_transacao FOREIGN KEY (id_transacao) REFERENCES public.transacao(id_transacao);


--
-- Name: imagem_obra fk_imagem_obra; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.imagem_obra
    ADD CONSTRAINT fk_imagem_obra FOREIGN KEY (id_obra) REFERENCES public.obra_arte(id_obra) ON DELETE CASCADE;


--
-- Name: localizacao_entrega fk_localizacao_transacao; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.localizacao_entrega
    ADD CONSTRAINT fk_localizacao_transacao FOREIGN KEY (id_transacao) REFERENCES public.transacao(id_transacao);


--
-- Name: notificacao fk_notificacao_usuario; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificacao
    ADD CONSTRAINT fk_notificacao_usuario FOREIGN KEY (id_usuario) REFERENCES public.usuario(id_usuario) ON DELETE CASCADE;


--
-- Name: obra_arte fk_obra_vendedor; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.obra_arte
    ADD CONSTRAINT fk_obra_vendedor FOREIGN KEY (id_vendedor) REFERENCES public.usuario(id_usuario);


--
-- Name: transacao fk_transacao_comprador; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacao
    ADD CONSTRAINT fk_transacao_comprador FOREIGN KEY (id_comprador) REFERENCES public.usuario(id_usuario);


--
-- Name: transacao fk_transacao_obra; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacao
    ADD CONSTRAINT fk_transacao_obra FOREIGN KEY (id_obra) REFERENCES public.obra_arte(id_obra);


--
-- Name: transacao fk_transacao_vendedor; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacao
    ADD CONSTRAINT fk_transacao_vendedor FOREIGN KEY (id_vendedor) REFERENCES public.usuario(id_usuario);


--
-- Name: mensagem mensagem_id_conversa_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.mensagem
    ADD CONSTRAINT mensagem_id_conversa_fkey FOREIGN KEY (id_conversa) REFERENCES public.conversa(id_conversa) ON DELETE CASCADE;


--
-- Name: mensagem mensagem_id_remetente_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.mensagem
    ADD CONSTRAINT mensagem_id_remetente_fkey FOREIGN KEY (id_remetente) REFERENCES public.usuario(id_usuario);


--
-- Name: recuperacao_senha recuperacao_senha_id_usuario_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.recuperacao_senha
    ADD CONSTRAINT recuperacao_senha_id_usuario_fkey FOREIGN KEY (id_usuario) REFERENCES public.usuario(id_usuario) ON DELETE CASCADE;


--
-- Name: visita visita_id_atelie_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visita
    ADD CONSTRAINT visita_id_atelie_fkey FOREIGN KEY (id_atelie) REFERENCES public.atelie(id_atelie) ON DELETE CASCADE;


--
-- Name: visita visita_id_visitante_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visita
    ADD CONSTRAINT visita_id_visitante_fkey FOREIGN KEY (id_visitante) REFERENCES public.usuario(id_usuario) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict 1LlBk3fKRFtWZy2cfzgUXuEkVD4YsslP19e9DD0NChvjnEGtRt5CbKXfjvtsKgM

