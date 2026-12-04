-- =============================================================================
-- Patrium — dados de teste em massa (somente desenvolvimento, NUNCA em produção)
--
-- Uso:
--   1. Suba o backend uma vez para o Flyway criar o schema.
--   2. psql -h localhost -U <usuario> -d patrium -f backend/scripts/seed-dados-teste.sql
--
-- Senha de todos os usuários criados aqui: 123456
-- Roda em uma única transação: se algo falhar, nada é gravado.
-- Não pode ser executado duas vezes no mesmo banco.
-- =============================================================================
\set ON_ERROR_STOP on
SET client_min_messages = warning;

BEGIN;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                 WHERE table_name = 'item' AND column_name = 'responsavel_atual') THEN
    RAISE EXCEPTION 'Schema desatualizado: suba o backend para o Flyway aplicar as migrações antes de rodar este script.';
  END IF;
  IF EXISTS (SELECT 1 FROM unidade_organizacional WHERE codigo = 'SEDE') THEN
    RAISE EXCEPTION 'Os dados de teste já foram inseridos neste banco.';
  END IF;
END $$;

SELECT setseed(0.2026);

-- -----------------------------------------------------------------------------
-- Funções auxiliares (temporárias, somem ao fim da sessão)
-- -----------------------------------------------------------------------------
CREATE FUNCTION pg_temp.pick(a anyarray) RETURNS anyelement LANGUAGE sql VOLATILE
AS $$ SELECT a[1 + floor(random() * cardinality(a))::int] $$;

CREATE FUNCTION pg_temp.entre(a timestamp, b timestamp) RETURNS timestamp LANGUAGE sql VOLATILE
AS $$ SELECT CASE WHEN b <= a THEN a ELSE a + random() * (b - a) END $$;

-- Distribuição puxada para datas recentes: o sistema "cresce" com o tempo.
CREATE FUNCTION pg_temp.recente(a timestamp, b timestamp) RETURNS timestamp LANGUAGE sql VOLATILE
AS $$ SELECT CASE WHEN b <= a THEN a ELSE a + sqrt(random()) * (b - a) END $$;

CREATE FUNCTION pg_temp.sem_acento(t text) RETURNS text LANGUAGE sql IMMUTABLE
AS $$ SELECT translate(lower(t), 'áàãâäéèêëíìîïóòõôöúùûüç ', 'aaaaaeeeeiiiiooooouuuuc') $$;

CREATE TEMP TABLE cfg AS
SELECT localtimestamp(0) AS agora,
       current_date AS hoje,
       coalesce((SELECT valor::int FROM parametro WHERE chave = 'EMPRESTIMO_PRAZO_DIAS'), 15) AS prazo_emprestimo,
       'JVBERi0xLjQKMSAwIG9iago8PCAvVHlwZSAvQ2F0YWxvZyAvUGFnZXMgMiAwIFIgPj4KZW5kb2JqCjIgMCBvYmoKPDwgL1R5cGUgL1BhZ2VzIC9LaWRzIFszIDAgUl0gL0NvdW50IDEgPj4KZW5kb2JqCjMgMCBvYmoKPDwgL1R5cGUgL1BhZ2UgL1BhcmVudCAyIDAgUiAvTWVkaWFCb3ggWzAgMCA2MTIgNzkyXSAvQ29udGVudHMgNCAwIFIgL1Jlc291cmNlcyA8PCAvRm9udCA8PCAvRjEgNSAwIFIgPj4gPj4gPj4KZW5kb2JqCjQgMCBvYmoKPDwgL0xlbmd0aCAyNTkgPj4Kc3RyZWFtCkJUIC9GMSAxOCBUZiA3MiA3NjAgVGQgKFBhdHJpdW0gLSBUZXJtbyBkZSBUcmFuc2ZlcmVuY2lhIE5vIE5OTk5OTikgVGogRVQKQlQgL0YxIDExIFRmIDcyIDczMCBUZCAoRG9jdW1lbnRvIGdlcmFkbyBhdXRvbWF0aWNhbWVudGUgcGFyYSBhbWJpZW50ZSBkZSB0ZXN0ZXMuKSBUaiBFVApCVCAvRjEgMTEgVGYgNzIgNzEyIFRkIChPcyBpdGVucyBsaXN0YWRvcyBuYSB0cmFuc2ZlcmVuY2lhIGZvcmFtIGVudHJlZ3VlcyBlIGNvbmZlcmlkb3MuKSBUaiBFVAplbmRzdHJlYW0KZW5kb2JqCjUgMCBvYmoKPDwgL1R5cGUgL0ZvbnQgL1N1YnR5cGUgL1R5cGUxIC9CYXNlRm9udCAvSGVsdmV0aWNhID4+CmVuZG9iagp4cmVmCjAgNgowMDAwMDAwMDAwIDY1NTM1IGYgCjAwMDAwMDAwMDkgMDAwMDAgbiAKMDAwMDAwMDA1OCAwMDAwMCBuIAowMDAwMDAwMTE1IDAwMDAwIG4gCjAwMDAwMDAyNDEgMDAwMDAgbiAKMDAwMDAwMDU1MCAwMDAwMCBuIAp0cmFpbGVyCjw8IC9TaXplIDYgL1Jvb3QgMSAwIFIgPj4Kc3RhcnR4cmVmCjYyMAolJUVPRgo=' AS pdf_b64,
       'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR4nGNgAAIAAAUAAXpeqz8AAAAASUVORK5CYII=' AS png_b64;

-- -----------------------------------------------------------------------------
-- Vocabulário usado na geração
-- -----------------------------------------------------------------------------
CREATE TEMP TABLE pool AS SELECT
  ARRAY['Ana','Beatriz','Bruno','Camila','Carlos','Daniel','Débora','Eduardo','Fernanda','Felipe','Gabriel','Gabriela',
        'Gustavo','Helena','Igor','Isabela','João','Juliana','Lucas','Larissa','Leonardo','Letícia','Marcos','Mariana',
        'Mateus','Natália','Otávio','Patrícia','Paulo','Rafael','Renata','Ricardo','Rodrigo','Sabrina','Samuel','Tatiane',
        'Thiago','Vanessa','Vinícius','Viviane','André','Aline','Diego','Elaine','Fábio','Giovana','Henrique','Jéssica',
        'Luiz','Mônica','Cláudia','Roberto','Sérgio','Priscila','Alexandre','Simone','Márcio','Cristina','Wagner','Luana']::text[] AS nomes,
  ARRAY['Silva','Santos','Oliveira','Souza','Rodrigues','Ferreira','Alves','Pereira','Lima','Gomes','Costa','Ribeiro',
        'Martins','Carvalho','Almeida','Lopes','Soares','Fernandes','Vieira','Barbosa','Rocha','Dias','Nascimento','Andrade',
        'Moreira','Nunes','Marques','Machado','Mendes','Freitas','Cardoso','Ramos','Gonçalves','Santana','Teixeira','Araújo',
        'Pinto','Correia','Moura','Cavalcanti','Batista','Campos','Monteiro','Xavier','Brito','Pacheco']::text[] AS sobrenomes,
  ARRAY['11','19','21','27','31','41','47','48','51','61','62','71','81','85','92']::text[] AS ddds,
  ARRAY['Kalunga Empresas','Magazine Luiza Empresas','Fast Shop Corporativo','Ingram Micro','Officer Distribuidora',
        'Allied Tecnologia','Leroy Merlin','Mercado Livre Empresas','Distribuidora Hospitalar Brasil','Móveis Corporativos Ltda',
        'Concessionária Autovia','Ferragens Paulista','Pregão Eletrônico 012/2023','Ata de Registro de Preços 045/2024']::text[] AS fornecedores,
  ARRAY['Uso administrativo','Atendimento ao público','Reserva técnica','Adquirido via pregão eletrônico','Recebido por doação',
        'Equipamento de uso compartilhado','Contrato de comodato','Substituição de equipamento antigo','Uso da equipe de campo',
        'Patrimônio etiquetado e conferido']::text[] AS notas_item,
  ARRAY['Sala 101','Sala 102','Sala 201','Sala 202','Sala 305','Recepção','Almoxarifado','Sala de Reuniões','Auditório',
        'Laboratório de Informática','Copa','Arquivo','Coordenação','Secretaria','Sala do Servidor','Biblioteca',
        'Atendimento ao Público','Sala da Diretoria','Depósito Interno','Estacionamento']::text[] AS locais,
  ARRAY['OBSOLETO','OBSOLETO','OBSOLETO','DANIFICADO','DANIFICADO','DESCARTADO','DESCARTADO','DOADO','VENDIDO',
        'PERDIDO','FURTADO','DEVOLVIDO','OUTRO']::text[] AS motivos_baixa,
  ARRAY['Laudo técnico de inservibilidade emitido','Equipamento sem condições de reparo','Leilão de bens inservíveis',
        'Doação para instituição parceira','Boletim de ocorrência registrado','Fim da vida útil','Custo de reparo superior ao valor do bem',
        'Devolvido ao fornecedor ao fim do contrato']::text[] AS obs_baixa,
  ARRAY['Reorganização do setor','Substituição de equipamento','Atendimento a chamado','Remanejamento de pessoal',
        'Abertura de nova unidade','Devolução ao depósito','Empréstimo para evento','Envio para manutenção corretiva',
        'Padronização do parque de equipamentos','Solicitação da secretaria','Mudança de endereço','Reposição de estoque']::text[] AS motivos_transf,
  ARRAY['Itens conferidos na saída','Transporte pela equipe de logística','Entregar na recepção da unidade',
        'Itens embalados com plástico bolha','Retirada agendada para o período da manhã']::text[] AS obs_transf,
  ARRAY['Item não pode ser liberado no momento','Destino sem espaço disponível','Solicitação sem justificativa suficiente',
        'Equipamento reservado para outro setor','Aguardar novo processo de compra']::text[] AS motivos_recusa,
  ARRAY['Solicitação feita em duplicidade','Mudança de planejamento do setor','Item precisou ir para manutenção',
        'Unidade de destino desistiu','Erro na seleção dos itens']::text[] AS motivos_cancel_transf,
  ARRAY['Problema identificado durante o expediente.','Usuários do setor relataram a falha.','Necessário atendimento com urgência.',
        'Favor verificar disponibilidade de técnico.','O equipamento é essencial para o atendimento ao público.',
        'A situação se repete há alguns dias.','Já tentamos reiniciar, sem sucesso.']::text[] AS detalhes_chamado,
  ARRAY['Realizada limpeza interna e troca da pasta térmica.','Peça substituída e equipamento testado.',
        'Configuração refeita e validada com o usuário.','Equipamento substituído por outro do depósito.',
        'Driver atualizado e sistema reiniciado.','Cabo de alimentação trocado.','Orientação repassada ao solicitante.',
        'Inventário concluído sem divergências.','Etiquetas patrimoniais reimpressas e afixadas.']::text[] AS solucoes,
  ARRAY['Atendimento concluído','Solução validada pelo solicitante','Encerrado após confirmação do usuário',
        'Sem retorno do solicitante em 5 dias úteis']::text[] AS encerramento_fechado,
  ARRAY['Aberto em duplicidade','Solicitante desistiu','Problema resolvido sem intervenção','Fora do escopo do suporte',
        'Chamado aberto por engano']::text[] AS encerramento_cancelado,
  ARRAY['O problema voltou a acontecer','A solução não resolveu completamente','Defeito reapareceu após poucos dias']::text[] AS motivos_reabertura,
  ARRAY['Alguma previsão de atendimento?','O problema voltou a acontecer hoje pela manhã.','Segue a foto do equipamento.',
        'Obrigado pelo retorno!','O equipamento está na sala da coordenação.','Podem vir após as 14h?',
        'Confirmo que agora está funcionando.','Precisamos do equipamento até sexta-feira.']::text[] AS coment_solicitante,
  ARRAY['Chamado recebido, vamos analisar.','Técnico agendado para amanhã pela manhã.','Peça de reposição solicitada ao fornecedor.',
        'Diagnóstico inicial feito, aguardando peça.','Equipamento encaminhado para a assistência técnica.',
        'Favor confirmar se o problema persiste.','Atualização de drivers realizada.','Visita técnica realizada no local.']::text[] AS coment_tecnico,
  ARRAY['Desligamento da empresa','Fim do contrato de prestação de serviço','Transferência para outro órgão',
        'Licença prolongada','Acesso duplicado','Solicitação da chefia imediata']::text[] AS motivos_inativacao;

-- =============================================================================
-- 1. Estrutura organizacional
-- =============================================================================
DO $$
DECLARE
  v_sede bigint; v_pai bigint; v_sec bigint;
  deptos text[] := ARRAY['Tecnologia da Informação','Recursos Humanos','Financeiro','Jurídico','Compras e Licitações',
                         'Logística','Manutenção Predial','Comercial','Marketing','Diretoria Executiva'];
  siglas text[] := ARRAY['TI','RH','FIN','JUR','CPL','LOG','MAN','COM','MKT','DIR'];
  nucleos text[] := ARRAY['Coordenação','Operações','Atendimento'];
  cidades text[] := ARRAY['São Paulo','Rio de Janeiro','Belo Horizonte','Curitiba','Porto Alegre','Salvador',
                          'Recife','Fortaleza','Brasília','Goiânia','Manaus','Florianópolis'];
  ufs text[] := ARRAY['SP','RJ','MG','PR','RS','BA','PE','CE','DF','GO','AM','SC'];
  setores_filial text[] := ARRAY['Administrativo','Comercial','TI Regional','Almoxarifado'];
  siglas_filial text[] := ARRAY['ADM','COM','TI','ALM'];
  depositos text[] := ARRAY['Centro de Distribuição Norte','Centro de Distribuição Sul','Centro de Distribuição Leste',
                            'Centro de Distribuição Oeste','Depósito de Manutenção','Depósito de Bens Inservíveis'];
  prefeituras text[] := ARRAY['Campinas','Sorocaba','Ribeirão Preto','Santos','Jundiaí','Piracicaba','Bauru','São José dos Campos'];
  secretarias text[] := ARRAY['Educação','Saúde','Administração','Fazenda','Obras e Serviços Públicos','Meio Ambiente',
                              'Assistência Social','Cultura e Turismo'];
  subs_secretaria text[] := ARRAY['Coordenadoria','Departamento Administrativo'];
  clientes text[] := ARRAY['Hospital São Lucas','Construtora Horizonte','Colégio Integrado Vértice','Rede Supermercados Bom Preço'];
  setores_cliente text[] := ARRAY['Administração','Operações','Atendimento'];
  i int; j int; k int;
BEGIN
  INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
  VALUES ('Sede Administrativa', 'SEDE', 'FILIAL', 'Matriz da empresa proprietária dos bens', NULL, TRUE)
  RETURNING id INTO v_sede;

  FOR i IN 1..cardinality(deptos) LOOP
    INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
    VALUES (deptos[i], 'SEDE-' || siglas[i], 'DEPARTAMENTO_INTERNO', 'Departamento da sede', v_sede, TRUE)
    RETURNING id INTO v_pai;
    FOR k IN 1..(2 + i % 2) LOOP
      INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
      VALUES (nucleos[k] || ' de ' || deptos[i], 'SEDE-' || siglas[i] || '-' || k, 'DEPARTAMENTO_INTERNO', NULL, v_pai, TRUE);
    END LOOP;
  END LOOP;

  FOR i IN 1..cardinality(cidades) LOOP
    INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
    VALUES ('Filial ' || cidades[i], 'FIL-' || ufs[i], 'FILIAL', 'Filial regional de ' || cidades[i] || '/' || ufs[i], NULL, TRUE)
    RETURNING id INTO v_pai;
    FOR k IN 1..cardinality(setores_filial) LOOP
      INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
      VALUES (setores_filial[k] || ' - ' || cidades[i], 'FIL-' || ufs[i] || '-' || siglas_filial[k], 'DEPARTAMENTO_INTERNO', NULL, v_pai, TRUE);
    END LOOP;
  END LOOP;

  FOR i IN 1..cardinality(depositos) LOOP
    INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
    VALUES (depositos[i], 'DEP-' || lpad((i + 1)::text, 2, '0'), 'DEPOSITO', 'Depósito de armazenagem de bens', NULL, TRUE);
  END LOOP;

  FOR i IN 1..cardinality(prefeituras) LOOP
    INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
    VALUES ('Prefeitura de ' || prefeituras[i], 'LOC-' || lpad(i::text, 2, '0'), 'LOCATARIO', 'Cliente locatário de equipamentos', NULL, TRUE)
    RETURNING id INTO v_pai;
    FOR j IN 1..cardinality(secretarias) LOOP
      INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
      VALUES ('Secretaria de ' || secretarias[j] || ' - ' || prefeituras[i], 'LOC-' || lpad(i::text, 2, '0') || '-S' || j,
              'DEPARTAMENTO_INTERNO', NULL, v_pai, TRUE)
      RETURNING id INTO v_sec;
      FOR k IN 1..cardinality(subs_secretaria) LOOP
        INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
        VALUES (subs_secretaria[k] || ' de ' || secretarias[j] || ' - ' || prefeituras[i],
                'LOC-' || lpad(i::text, 2, '0') || '-S' || j || '-' || k, 'DEPARTAMENTO_INTERNO', NULL, v_sec, TRUE);
      END LOOP;
    END LOOP;
  END LOOP;

  FOR i IN 1..cardinality(clientes) LOOP
    INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
    VALUES (clientes[i], 'CLI-' || lpad(i::text, 2, '0'), 'LOCATARIO', 'Cliente corporativo locatário', NULL, TRUE)
    RETURNING id INTO v_pai;
    FOR k IN 1..cardinality(setores_cliente) LOOP
      INSERT INTO unidade_organizacional (nome, codigo, tipo, descricao, unidade_pai_id, ativa)
      VALUES (setores_cliente[k] || ' - ' || clientes[i], 'CLI-' || lpad(i::text, 2, '0') || '-' || k, 'DEPARTAMENTO_INTERNO', NULL, v_pai, TRUE);
    END LOOP;
  END LOOP;
END $$;

-- Algumas unidades-folha inativas (sem itens, como o sistema exige).
UPDATE unidade_organizacional
SET ativa = FALSE, data_inativacao = localtimestamp(0) - (random() * interval '300 days')
WHERE id IN (
  SELECT x.id FROM unidade_organizacional x
  WHERE x.codigo ~ '^(SEDE|FIL|LOC|CLI)-.*-'
    AND NOT EXISTS (SELECT 1 FROM unidade_organizacional c WHERE c.unidade_pai_id = x.id)
  ORDER BY random() LIMIT 8);

CREATE TEMP TABLE su AS
SELECT id, nome, tipo,
       CASE WHEN codigo ~ '^(LOC|CLI|PREF|SEC)' THEN 'EXTERNO'
            WHEN tipo = 'DEPOSITO' THEN 'DEPOSITO'
            ELSE 'INTERNO' END AS grupo
FROM unidade_organizacional WHERE ativa;

CREATE TEMP TABLE su_arr AS SELECT array_agg(id ORDER BY id) AS ids, array_agg(nome ORDER BY id) AS nomes FROM su;

CREATE TEMP TABLE unid_sorteio AS
SELECT array_agg(su.id) AS ids
FROM su CROSS JOIN LATERAL generate_series(1, CASE su.grupo WHEN 'DEPOSITO' THEN 25 WHEN 'INTERNO' THEN 3 ELSE 2 END);

-- Localizações físicas
INSERT INTO localizacao (nome, descricao, unidade_organizacional_id, ativa)
SELECT CASE WHEN su.grupo = 'DEPOSITO'
            THEN (ARRAY['Galpão A','Galpão B','Galpão C','Doca de Recebimento','Área de Triagem','Prateleiras - Setor 1',
                        'Prateleiras - Setor 2','Área de Descarte','Sala Climatizada','Pátio Externo'])[g]
            ELSE p.locais[1 + ((g - 1 + su.id::int) % cardinality(p.locais))] END,
       CASE WHEN random() < 0.6 THEN 'Localização física em ' || su.nome END,
       su.id, TRUE
FROM su
CROSS JOIN pool p
CROSS JOIN LATERAL generate_series(1, CASE WHEN su.grupo = 'DEPOSITO' THEN 10
                                           WHEN su.tipo IN ('FILIAL','LOCATARIO') THEN 4
                                           ELSE 2 + (su.id % 3)::int END) g
WHERE NOT EXISTS (SELECT 1 FROM localizacao l WHERE l.unidade_organizacional_id = su.id);

UPDATE localizacao SET ativa = FALSE
WHERE id IN (SELECT id FROM localizacao WHERE ativa AND descricao IS NULL ORDER BY random() LIMIT 25);

CREATE TEMP TABLE ul AS
SELECT unidade_organizacional_id AS unidade_id, array_agg(id ORDER BY id) AS locs
FROM localizacao WHERE ativa AND unidade_organizacional_id IS NOT NULL GROUP BY 1;

-- =============================================================================
-- 2. Categorias e catálogo de modelos
-- =============================================================================
CREATE TEMP TABLE catalogo (id serial PRIMARY KEY, pai text, sub text, marca text, modelo text, pmin numeric, pmax numeric, peso int);

INSERT INTO catalogo (pai, sub, marca, modelo, pmin, pmax, peso) VALUES
  ('Informatica','Notebooks','Dell','Latitude 5440',4500,7500,30),
  ('Informatica','Notebooks','Lenovo','ThinkPad E14',4200,6800,30),
  ('Informatica','Notebooks','HP','ProBook 450 G10',4000,6500,25),
  ('Informatica','Notebooks','Apple','MacBook Air M2',8000,11000,6),
  ('Informatica','Notebooks','Acer','Aspire 5',2800,4000,12),
  ('Informatica','Monitores','LG','24MK430H',700,1100,30),
  ('Informatica','Monitores','Dell','P2422H',1000,1600,30),
  ('Informatica','Monitores','Samsung','S24C310',650,950,20),
  ('Informatica','Monitores','AOC','24B2XH',600,900,20),
  ('Informatica','Desktops','Dell','OptiPlex 7010',3500,5500,30),
  ('Informatica','Desktops','Lenovo','ThinkCentre M70q',3200,5000,25),
  ('Informatica','Desktops','HP','ProDesk 400 G9',3300,5200,20),
  ('Informatica','Desktops','Positivo','Master D610',2500,3800,20),
  ('Informatica','Impressoras','HP','LaserJet Pro M404dn',1800,2600,10),
  ('Informatica','Impressoras','Brother','HL-L5102DW',1500,2200,10),
  ('Informatica','Impressoras','Epson','EcoTank L3250',1000,1500,10),
  ('Informatica','Impressoras','Samsung','Xpress M2020',700,1000,5),
  ('Informatica','Servidores','Dell','PowerEdge R650',35000,60000,2),
  ('Informatica','Servidores','HPE','ProLiant DL380 Gen10',40000,70000,2),
  ('Informatica','Servidores','Lenovo','ThinkSystem SR650',38000,65000,1),
  ('Informatica','Equipamentos de Rede','Cisco','Catalyst 2960-X',6000,12000,4),
  ('Informatica','Equipamentos de Rede','Ubiquiti','UniFi AP AC Pro',900,1400,8),
  ('Informatica','Equipamentos de Rede','TP-Link','TL-SG1024',500,900,6),
  ('Informatica','Equipamentos de Rede','MikroTik','RB4011',1500,2300,3),
  ('Informatica','Equipamentos de Rede','Fortinet','FortiGate 60F',5000,9000,2),
  ('Informatica','Tablets','Samsung','Galaxy Tab A8',1300,1900,8),
  ('Informatica','Tablets','Apple','iPad 10ª geração',3800,5000,4),
  ('Informatica','Tablets','Lenovo','Tab M10',1000,1500,5),
  ('Informatica','Nobreaks','SMS','Station II 1400VA',700,1100,10),
  ('Informatica','Nobreaks','APC','Back-UPS 1500VA',1200,1800,8),
  ('Informatica','Nobreaks','Ragtech','Easy Way 1200VA',600,900,6),
  ('Informatica','Scanners','Fujitsu','fi-7160',5000,7500,2),
  ('Informatica','Scanners','Epson','DS-530 II',3000,4200,3),
  ('Informatica','Scanners','Canon','DR-C225 II',2500,3500,3),
  ('Mobiliario','Cadeiras','Flexform','Uni',900,1500,25),
  ('Mobiliario','Cadeiras','Cavaletti','Air',800,1300,25),
  ('Mobiliario','Cadeiras','Frisokar','Presidente',500,900,25),
  ('Mobiliario','Cadeiras','Plaxmetal','Diretor',700,1100,15),
  ('Mobiliario','Mesas','Pandin','Mesa Reta 1,40m',500,900,25),
  ('Mobiliario','Mesas','Marelli','Mesa em L',900,1600,15),
  ('Mobiliario','Mesas','Alberflex','Mesa de Reunião 2,40m',1500,3000,6),
  ('Mobiliario','Armários','Pandin','Armário Alto 2 Portas',700,1200,12),
  ('Mobiliario','Armários','Pandin','Armário Baixo',400,700,10),
  ('Mobiliario','Armários','Fiel','Armário de Aço',600,1000,10),
  ('Mobiliario','Arquivos e Gaveteiros','Fiel','Arquivo 4 Gavetas',600,1000,10),
  ('Mobiliario','Arquivos e Gaveteiros','Pandin','Gaveteiro Volante',300,550,15),
  ('Mobiliario','Estantes','Fiel','Estante de Aço 6 Prateleiras',250,450,12),
  ('Mobiliario','Estantes','Pandin','Estante Biblioteca',600,1000,5),
  ('Mobiliario','Sofás e Longarinas','Cavaletti','Longarina 3 Lugares',700,1200,8),
  ('Mobiliario','Sofás e Longarinas','Frisokar','Sofá Recepção',1500,2600,3),
  ('Veiculos','Automóveis','Fiat','Cronos 1.3',85000,100000,2),
  ('Veiculos','Automóveis','Volkswagen','Polo TSI',95000,115000,2),
  ('Veiculos','Automóveis','Chevrolet','Onix 1.0',80000,95000,2),
  ('Veiculos','Automóveis','Toyota','Corolla XEi',140000,170000,1),
  ('Veiculos','Utilitários','Fiat','Strada Endurance',90000,110000,2),
  ('Veiculos','Utilitários','Renault','Master Furgão',190000,230000,1),
  ('Veiculos','Utilitários','Mercedes-Benz','Sprinter',250000,320000,1),
  ('Veiculos','Motocicletas','Honda','CG 160 Fan',14000,17000,2),
  ('Veiculos','Motocicletas','Yamaha','Factor 150',13000,15500,1),
  ('Eletroeletrônicos','Projetores','Epson','PowerLite E20',3500,4500,6),
  ('Eletroeletrônicos','Projetores','BenQ','MS560',2800,3600,5),
  ('Eletroeletrônicos','Televisores','Samsung','Crystal UHD 50"',2400,3200,6),
  ('Eletroeletrônicos','Televisores','LG','UHD 55"',2900,3800,5),
  ('Eletroeletrônicos','Caixas de Som','JBL','EON 710',4000,5500,2),
  ('Eletroeletrônicos','Câmeras Fotográficas','Canon','EOS Rebel T7',3200,4200,2),
  ('Telefonia e Comunicação','Telefones IP','Grandstream','GXP1625',300,450,15),
  ('Telefonia e Comunicação','Telefones IP','Yealink','T31P',350,500,15),
  ('Telefonia e Comunicação','Smartphones','Samsung','Galaxy A54',1800,2400,8),
  ('Telefonia e Comunicação','Smartphones','Motorola','Moto G84',1400,1900,8),
  ('Telefonia e Comunicação','Smartphones','Apple','iPhone 13',3800,4800,3),
  ('Telefonia e Comunicação','Rádios Comunicadores','Motorola','DEP450',1600,2200,4),
  ('Telefonia e Comunicação','Centrais Telefônicas','Intelbras','Impacta 140',2500,3500,1),
  ('Climatização','Ar-condicionado','LG','Dual Inverter 12000 BTUs',2400,3200,10),
  ('Climatização','Ar-condicionado','Samsung','WindFree 18000 BTUs',3800,4800,6),
  ('Climatização','Ar-condicionado','Midea','Xtreme 9000 BTUs',1800,2400,8),
  ('Climatização','Ar-condicionado','Springer Midea','Piso-Teto 36000 BTUs',7500,9500,2),
  ('Climatização','Ventiladores','Arno','Turbo Silêncio 40cm',200,320,6),
  ('Climatização','Purificadores de Água','Libell','Acqua Flex',900,1300,5),
  ('Climatização','Purificadores de Água','IBBL','FR600',700,1000,5),
  ('Equipamentos Médicos','Desfibriladores','Philips','HeartStart FRx',9000,13000,1),
  ('Equipamentos Médicos','Monitores Multiparamétricos','Mindray','uMEC12',18000,25000,1),
  ('Equipamentos Médicos','Macas Hospitalares','Hospimetal','Maca Hidráulica',3500,5500,2),
  ('Equipamentos Médicos','Autoclaves','Cristófoli','Vitale 21L',4500,6500,1),
  ('Equipamentos Médicos','Cadeiras de Rodas','Jaguaribe','Encosto Fixo',700,1100,3),
  ('Ferramentas e Máquinas','Furadeiras','Bosch','GSB 13 RE',350,500,4),
  ('Ferramentas e Máquinas','Furadeiras','Makita','HP1640',380,520,3),
  ('Ferramentas e Máquinas','Geradores','Branco','B4T 3500',4500,6000,1),
  ('Ferramentas e Máquinas','Lavadoras de Alta Pressão','Kärcher','HD 585',2800,3800,2),
  ('Ferramentas e Máquinas','Escadas','Alumasa','Escada 8 Degraus',350,550,3),
  ('Segurança Patrimonial','Câmeras de Segurança','Intelbras','VHD 1220 B',180,280,10),
  ('Segurança Patrimonial','Câmeras de Segurança','Hikvision','DS-2CD1043',300,450,8),
  ('Segurança Patrimonial','Gravadores DVR/NVR','Intelbras','MHDX 1116',900,1400,3),
  ('Segurança Patrimonial','Controles de Acesso','Control iD','iDAccess',1300,1900,3),
  ('Segurança Patrimonial','Extintores','Kidde','Extintor PQS 6kg',120,200,10),
  ('Eletrodomésticos','Geladeiras','Electrolux','Frost Free 380L',2600,3500,4),
  ('Eletrodomésticos','Geladeiras','Consul','Frost Free 340L',2200,2900,4),
  ('Eletrodomésticos','Micro-ondas','Panasonic','32L',600,850,5),
  ('Eletrodomésticos','Micro-ondas','Electrolux','31L',550,800,5),
  ('Eletrodomésticos','Cafeteiras','Oster','Cafeteira Industrial 4L',500,800,3),
  ('Eletrodomésticos','Bebedouros','Libell','Bebedouro Industrial 50L',1300,1900,3),
  ('Material Didático e Escolar','Lousas Digitais','Positivo','Lousa Interativa 86"',14000,19000,1),
  ('Material Didático e Escolar','Carteiras Escolares','Desk','Carteira Universitária',250,400,12),
  ('Material Didático e Escolar','Kits de Robótica','LEGO Education','SPIKE Prime',3500,4500,2);

INSERT INTO categoria_item (nome, ativa, categoria_pai_id)
SELECT DISTINCT pai, TRUE, NULL::bigint FROM catalogo
ON CONFLICT (nome) DO NOTHING;

INSERT INTO categoria_item (nome, ativa, categoria_pai_id)
SELECT DISTINCT c.sub, TRUE, p.id FROM catalogo c JOIN categoria_item p ON p.nome = c.pai
ON CONFLICT (nome) DO NOTHING;

INSERT INTO categoria_item (nome, ativa, categoria_pai_id) VALUES
  ('Aparelhos de Fax', FALSE, (SELECT id FROM categoria_item WHERE nome = 'Telefonia e Comunicação')),
  ('Retroprojetores', FALSE, (SELECT id FROM categoria_item WHERE nome = 'Eletroeletrônicos'))
ON CONFLICT (nome) DO NOTHING;

ALTER TABLE catalogo ADD COLUMN categoria_id bigint;
UPDATE catalogo c SET categoria_id = ci.id FROM categoria_item ci WHERE ci.nome = c.sub;

CREATE TEMP TABLE cat_sorteio AS
SELECT array_agg(c.id) AS ids FROM catalogo c CROSS JOIN LATERAL generate_series(1, c.peso);

-- =============================================================================
-- 3. Usuários
-- =============================================================================
INSERT INTO users (name, last_name, registration_number, password, user_role, status, created_at, unidade_id, email, telefone)
SELECT s.nome, s.sobrenome, s.matricula,
       '$2b$10$J91QoxkYasRJ7QaNrwGHAeNC9Cq8iB/9/wtwZ87HOUwwd80E4fqxO',
       s.papel,
       CASE WHEN s.papel <> 'ADMIN' AND s.r_status < 0.07 THEN 'INATIVO' ELSE 'ATIVO' END,
       s.criado,
       CASE WHEN s.papel = 'USER' THEN s.unid_externa
            WHEN s.papel = 'OPERATOR' AND s.r_unid < 0.75 THEN s.unid_interna END,
       CASE WHEN s.r_email < 0.85 THEN pg_temp.sem_acento(s.nome) || '.' || pg_temp.sem_acento(s.sobrenome) || '.' || s.matricula
                                       || CASE WHEN s.papel = 'USER' THEN '@cliente.com.br' ELSE '@patrium.com.br' END END,
       CASE WHEN s.r_tel < 0.75 THEN '(' || s.ddd || ') 9' || lpad(floor(random() * 10000)::int::text, 4, '0')
                                     || '-' || lpad(floor(random() * 10000)::int::text, 4, '0') END
FROM (
  SELECT b.papel, b.matricula,
         pg_temp.pick(p.nomes) AS nome, pg_temp.pick(p.sobrenomes) AS sobrenome, pg_temp.pick(p.ddds) AS ddd,
         pg_temp.entre(cfg.agora - interval '3 years', cfg.agora - interval '20 days') AS criado,
         (SELECT pg_temp.pick(array_agg(id)) FROM su WHERE grupo = 'EXTERNO' AND b.matricula IS NOT NULL) AS unid_externa,
         (SELECT pg_temp.pick(array_agg(id)) FROM su WHERE grupo <> 'EXTERNO' AND b.matricula IS NOT NULL) AS unid_interna,
         random() AS r_status, random() AS r_unid, random() AS r_email, random() AS r_tel
  FROM (
    SELECT 'ADMIN' AS papel, 'adm' || lpad(g::text, 3, '0') AS matricula FROM generate_series(2, 5) g
    UNION ALL SELECT 'OPERATOR', 'op' || lpad(g::text, 3, '0') FROM generate_series(3, 80) g
    UNION ALL SELECT 'USER', 'user' || lpad(g::text, 3, '0') FROM generate_series(6, 320) g
  ) b
  CROSS JOIN pool p CROSS JOIN cfg
) s;

INSERT INTO historico_inativacao_usuario (nome_usuario_inativado, sobrenome_usuario_inativado, matricula_usuario_inativado,
                                          matricula_responsavel, motivo, data_hora)
SELECT u.name, u.last_name, u.registration_number,
       pg_temp.pick(ARRAY['adm002','adm003','adm004']), pg_temp.pick(p.motivos_inativacao),
       pg_temp.entre(u.created_at, cfg.agora - interval '1 day')
FROM users u CROSS JOIN pool p CROSS JOIN cfg
WHERE u.status = 'INATIVO' AND u.registration_number ~ '^(op|user)[0-9]{3}$'
  AND u.registration_number NOT IN ('user003');

CREATE TEMP TABLE atores AS
SELECT row_number() OVER (ORDER BY id)::int AS n, id, name || ' ' || last_name AS nome, registration_number AS matricula
FROM users WHERE user_role IN ('ADMIN','OPERATOR') AND status = 'ATIVO';
CREATE TEMP TABLE atores_info AS SELECT count(*)::int AS total FROM atores;

CREATE TEMP TABLE clientes AS
SELECT row_number() OVER (ORDER BY id)::int AS n, id, unidade_id, name || ' ' || last_name AS nome, registration_number AS matricula
FROM users WHERE user_role = 'USER' AND status = 'ATIVO' AND unidade_id IS NOT NULL;
CREATE TEMP TABLE clientes_info AS SELECT count(*)::int AS total FROM clientes;

CREATE TEMP TABLE adm AS
SELECT id, name || ' ' || last_name AS nome, registration_number AS matricula
FROM users WHERE user_role = 'ADMIN' AND status = 'ATIVO' ORDER BY id LIMIT 1;

-- =============================================================================
-- 4. Itens (60.000)
-- =============================================================================
INSERT INTO item (marca, modelo, patrimonio, data_aquisicao, fornecedor, unidade_responsavel_id, localizacao_id,
                  status, condicao, categoria_id, numero_serie, descricao, valor_aquisicao)
SELECT y.marca, y.modelo, y.patrimonio, y.aquisicao, y.fornecedor, y.unidade_id, y.localizacao_id, y.status,
       CASE
         WHEN y.status = 'MANUTENCAO' THEN CASE WHEN y.r_cond < 0.6 THEN 'DANIFICADO' WHEN y.r_cond < 0.9 THEN 'REGULAR' ELSE 'CRITICA' END
         WHEN y.anos < 1 THEN CASE WHEN y.r_cond < 0.75 THEN 'NOVO' ELSE 'BOM' END
         WHEN y.anos < 4 THEN CASE WHEN y.r_cond < 0.08 THEN 'NOVO' WHEN y.r_cond < 0.70 THEN 'BOM'
                                   WHEN y.r_cond < 0.95 THEN 'REGULAR' ELSE 'DANIFICADO' END
         ELSE CASE WHEN y.r_cond < 0.30 THEN 'BOM' WHEN y.r_cond < 0.75 THEN 'REGULAR'
                   WHEN y.r_cond < 0.93 THEN 'DANIFICADO' ELSE 'CRITICA' END
       END,
       y.categoria_id, y.numero_serie, y.descricao, y.valor
FROM (
  SELECT x.*, c.marca, c.modelo, c.categoria_id,
         'PAT-' || to_char(x.n, 'FM000000') AS patrimonio,
         (cfg.hoje - x.aquisicao) / 365.0 AS anos,
         CASE WHEN x.r_forn < 0.45 THEN c.marca || ' Brasil' ELSE p.fornecedores[1 + floor(x.r_forn2 * cardinality(p.fornecedores))::int] END AS fornecedor,
         CASE WHEN x.r_loc < 0.88 AND ul.locs IS NOT NULL THEN ul.locs[1 + floor(x.r_loc2 * cardinality(ul.locs))::int] END AS localizacao_id,
         CASE WHEN x.aquisicao > cfg.hoje - 120 AND x.r_status < 0.45 THEN 'REGISTRADO'
              WHEN x.r_status < 0.80 THEN 'ATIVO'
              WHEN x.r_status < 0.88 THEN 'REGISTRADO'
              WHEN x.r_status < 0.975 THEN 'MANUTENCAO'
              ELSE 'PERDIDO' END AS status,
         CASE WHEN x.r_serie < 0.93
              THEN upper(left(regexp_replace(c.marca, '[^A-Za-z]', '', 'g'), 3)) || upper(substr(md5('serie-' || x.n), 1, 10)) END AS numero_serie,
         CASE WHEN x.r_desc < 0.7 THEN p.notas_item[1 + floor(x.r_desc2 * cardinality(p.notas_item))::int] END AS descricao,
         round(c.pmin + x.r_valor::numeric * (c.pmax - c.pmin), 2) AS valor
  FROM (
    SELECT g AS n,
           cs.ids[1 + floor(random() * cardinality(cs.ids))::int] AS catalogo_id,
           us.ids[1 + floor(random() * cardinality(us.ids))::int] AS unidade_id,
           date '2014-01-01' + floor(sqrt(random()) * (current_date - 20 - date '2014-01-01'))::int AS aquisicao,
           random() AS r_forn, random() AS r_forn2, random() AS r_loc, random() AS r_loc2, random() AS r_status,
           random() AS r_cond, random() AS r_serie, random() AS r_desc, random() AS r_desc2, random() AS r_valor
    FROM generate_series(1, 60000) g CROSS JOIN cat_sorteio cs CROSS JOIN unid_sorteio us
  ) x
  JOIN catalogo c ON c.id = x.catalogo_id
  LEFT JOIN ul ON ul.unidade_id = x.unidade_id
  CROSS JOIN cfg CROSS JOIN pool p
) y;

-- Baixas: itens antigos têm muito mais chance de terem sido baixados.
UPDATE item i
SET status = 'BAIXADO',
    data_baixa = b.data_baixa,
    motivo_baixa = b.motivo,
    observacao_baixa = b.obs,
    usuario_baixa = a.matricula,
    condicao = CASE WHEN b.motivo IN ('DANIFICADO','DESCARTADO') THEN 'CRITICA' ELSE i.condicao END
FROM (
  SELECT it.id,
         pg_temp.entre((it.data_aquisicao + 180)::timestamp + interval '9 hours', cfg.agora - interval '1 day') AS data_baixa,
         CASE WHEN it.status = 'PERDIDO' THEN pg_temp.pick(ARRAY['PERDIDO','FURTADO']) ELSE pg_temp.pick(p.motivos_baixa) END AS motivo,
         CASE WHEN random() < 0.75 THEN pg_temp.pick(p.obs_baixa) END AS obs,
         1 + floor(random() * ai.total)::int AS ator_n
  FROM item it CROSS JOIN cfg CROSS JOIN pool p CROSS JOIN atores_info ai
  WHERE it.patrimonio ~ '^PAT-[0-9]{6}$'
    AND it.data_aquisicao < cfg.hoje - 200
    AND random() < CASE WHEN it.status = 'PERDIDO' THEN 0.6
                        WHEN it.data_aquisicao < date '2018-01-01' THEN 0.40
                        WHEN it.data_aquisicao < date '2021-01-01' THEN 0.15
                        ELSE 0.03 END
) b
JOIN atores a ON a.n = b.ator_n
WHERE i.id = b.id;

-- Itens com alguém responsável: parte por atribuição, parte por empréstimo (alguns vencidos).
UPDATE item i
SET responsavel_atual = r.pessoa,
    emprestimo_data = CASE WHEN r.emprestimo THEN r.quando END,
    emprestimo_devolucao_prevista = CASE WHEN r.emprestimo THEN r.quando::date + cfg.prazo_emprestimo END
FROM (
  SELECT it.id, pg_temp.pick(p.nomes) || ' ' || pg_temp.pick(p.sobrenomes) AS pessoa,
         random() < 0.4 AS emprestimo,
         pg_temp.entre(cfg.agora - interval '25 days', cfg.agora - interval '1 hour') AS quando
  FROM item it CROSS JOIN pool p CROSS JOIN cfg
  WHERE it.status = 'ATIVO' AND it.patrimonio ~ '^PAT-[0-9]{6}$' AND random() < 0.09
) r
CROSS JOIN cfg
WHERE i.id = r.id;

-- =============================================================================
-- 5. Transferências (10.000)
-- =============================================================================
-- Cada item entra em no máximo uma transferência; itens baixados ficam de fora.
CREATE TEMP TABLE it_pool AS
SELECT i.id, i.unidade_responsavel_id AS unidade_id, i.localizacao_id, i.data_aquisicao,
       CASE WHEN i.status IN ('ATIVO','REGISTRADO') AND i.responsavel_atual IS NULL AND random() < 0.05 THEN 'ABERTA'
            ELSE 'HIST' END AS pool
FROM item i
WHERE i.patrimonio ~ '^PAT-[0-9]{6}$' AND i.status <> 'BAIXADO';

CREATE TEMP TABLE it_rank AS
SELECT ip.*, row_number() OVER (PARTITION BY pool, unidade_id ORDER BY random()) AS rn FROM it_pool ip;

CREATE TEMP TABLE pool_unid AS SELECT pool, array_agg(unidade_id) AS ids FROM it_pool GROUP BY pool;

CREATE TEMP TABLE tr AS
SELECT x.n, x.classe,
       pu.ids[1 + floor(x.r_ancora * cardinality(pu.ids))::int] AS ancora,
       CASE WHEN x.r_qtd < 0.55 THEN 1 WHEN x.r_qtd < 0.75 THEN 2 WHEN x.r_qtd < 0.87 THEN 3 WHEN x.r_qtd < 0.95 THEN 4 ELSE 5 END AS qtd,
       CASE WHEN x.classe = 'ABERTA'
            THEN CASE WHEN x.r_st < 0.40 THEN 'SOLICITADA' WHEN x.r_st < 0.68 THEN 'APROVADA' ELSE 'EM_TRANSITO' END
            ELSE CASE WHEN x.r_st < 0.78 THEN 'RECEBIDA' WHEN x.r_st < 0.89 THEN 'RECUSADA' ELSE 'CANCELADA' END END AS status
FROM (
  SELECT g AS n, CASE WHEN random() < 0.06 THEN 'ABERTA' ELSE 'HIST' END AS classe,
         random() AS r_ancora, random() AS r_qtd, random() AS r_st
  FROM generate_series(1, 10000) g
) x
JOIN pool_unid pu ON pu.pool = x.classe;

CREATE TEMP TABLE tr_ofs AS
SELECT tr.*, (sum(qtd) OVER (PARTITION BY classe, ancora ORDER BY n) - qtd)::int AS inicio FROM tr;

CREATE TEMP TABLE tr_itens AS
SELECT t.n, r.id AS item_id, r.unidade_id, r.localizacao_id, r.data_aquisicao
FROM tr_ofs t
JOIN it_rank r ON r.pool = t.classe AND r.unidade_id = t.ancora AND r.rn > t.inicio AND r.rn <= t.inicio + t.qtd;

CREATE TEMP TABLE trf AS
SELECT z.*,
       CASE WHEN z.status IN ('APROVADA','EM_TRANSITO','RECEBIDA','RECUSADA') OR (z.status = 'CANCELADA' AND z.etapa >= 2)
            THEN LEAST(z.d_solic + z.i1, z.limite) END AS d_aprov,
       CASE WHEN z.status IN ('EM_TRANSITO','RECEBIDA') OR (z.status = 'CANCELADA' AND z.etapa = 3)
            THEN LEAST(z.d_solic + z.i1 + z.i2, z.limite) END AS d_envio,
       CASE WHEN z.status = 'RECEBIDA' THEN LEAST(z.d_solic + z.i1 + z.i2 + z.i3, z.limite) END AS d_receb,
       CASE WHEN z.status = 'CANCELADA'
            THEN LEAST(z.d_solic + CASE z.etapa WHEN 1 THEN interval '0' WHEN 2 THEN z.i1 ELSE z.i1 + z.i2 END + z.ic, z.limite) END AS d_canc
FROM (
  SELECT w.*,
         CASE WHEN w.status = 'RECEBIDA' THEN w.ancora ELSE w.outra END AS destino,
         CASE WHEN w.r_loc_dest < 0.75 AND uld.locs IS NOT NULL
              THEN uld.locs[1 + floor((w.r_loc_dest / 0.75) * cardinality(uld.locs))::int] END AS loc_destino,
         CASE WHEN ulo.locs IS NOT NULL THEN ulo.locs[1 + floor(w.r_loc_orig * cardinality(ulo.locs))::int] END AS loc_origem_receb,
         CASE WHEN w.classe = 'ABERTA'
              THEN pg_temp.entre(GREATEST(w.max_aq + 10, (cfg.agora - interval '25 days')::date)::timestamp + interval '8 hours',
                                 cfg.agora - interval '2 hours')
              ELSE pg_temp.recente(GREATEST(w.max_aq + 10, (cfg.agora - interval '3 years')::date)::timestamp + interval '8 hours',
                                   cfg.agora - interval '3 days') END AS d_solic,
         cfg.agora - interval '10 minutes' AS limite
  FROM (
    SELECT t.n, t.classe, t.status, t.ancora, q.qtd_real, q.max_aq,
           CASE WHEN sa.ids[k.k1] = t.ancora THEN sa.ids[1 + (k.k1 % cardinality(sa.ids))] ELSE sa.ids[k.k1] END AS outra,
           1 + floor(random() * ai.total)::int AS sol_n,
           1 + floor(random() * ai.total)::int AS aprov_n,
           1 + floor(random() * ai.total)::int AS receb_n,
           1 + floor(random() * 3)::int AS etapa,
           interval '1 hour' + random() * interval '47 hours' AS i1,
           interval '1 hour' + random() * interval '71 hours' AS i2,
           interval '2 hours' + random() * interval '6 days' AS i3,
           interval '1 hour' + random() * interval '5 days' AS ic,
           random() AS r_loc_dest, random() AS r_loc_orig, random() AS r_doc,
           pg_temp.pick(p.motivos_transf) AS motivo,
           CASE WHEN random() < 0.3 THEN pg_temp.pick(p.obs_transf) END AS observacao,
           CASE WHEN t.status = 'RECUSADA' THEN pg_temp.pick(p.motivos_recusa)
                WHEN t.status = 'CANCELADA' THEN pg_temp.pick(p.motivos_cancel_transf) END AS motivo_canc
    FROM tr_ofs t
    JOIN (SELECT n, count(*)::int AS qtd_real, max(data_aquisicao) AS max_aq FROM tr_itens GROUP BY n) q ON q.n = t.n
    CROSS JOIN su_arr sa CROSS JOIN atores_info ai CROSS JOIN pool p
    CROSS JOIN LATERAL (SELECT 1 + floor(random() * cardinality(sa.ids))::int AS k1 WHERE t.n IS NOT NULL) k
  ) w
  LEFT JOIN ul uld ON uld.unidade_id = CASE WHEN w.status = 'RECEBIDA' THEN w.ancora ELSE w.outra END
  LEFT JOIN ul ulo ON ulo.unidade_id = w.outra
  CROSS JOIN cfg
) z;

ALTER TABLE transferencia ADD COLUMN seed_n int;

INSERT INTO transferencia (unidade_destino_id, localizacao_destino_id, tipo, status, motivo, observacao, solicitante_id,
                           responsavel_aprovacao_id, responsavel_recebimento_id, data_solicitacao, data_aprovacao,
                           data_envio, data_recebimento, data_cancelamento, motivo_cancelamento, seed_n)
SELECT f.destino, f.loc_destino, CASE WHEN f.destino IS NULL THEN 'INTERNA' ELSE 'ENTRE_UNIDADES' END, f.status, f.motivo, f.observacao, s.id,
       CASE WHEN f.d_aprov IS NOT NULL THEN ap.id END,
       CASE WHEN f.status = 'RECEBIDA' THEN rc.id END,
       f.d_solic, f.d_aprov, f.d_envio, f.d_receb, f.d_canc, f.motivo_canc, f.n
FROM trf f
JOIN atores s ON s.n = f.sol_n
JOIN atores ap ON ap.n = f.aprov_n
JOIN atores rc ON rc.n = f.receb_n
ORDER BY f.d_solic;

INSERT INTO item_transferencia (transferencia_id, item_id, unidade_origem_id, localizacao_origem_id, papel,
                                unidade_destino_id, localizacao_destino_id)
SELECT t.id, ti.item_id,
       CASE WHEN f.status = 'RECEBIDA' THEN f.outra ELSE ti.unidade_id END,
       CASE WHEN f.status = 'RECEBIDA' THEN f.loc_origem_receb ELSE ti.localizacao_id END,
       'MOVIMENTADO', f.destino, f.loc_destino
FROM tr_itens ti JOIN trf f ON f.n = ti.n JOIN transferencia t ON t.seed_n = f.n;

-- Itens recebidos ficam na localização de destino; itens em trânsito ficam "Transferido".
UPDATE item i SET localizacao_id = f.loc_destino
FROM tr_itens ti JOIN trf f ON f.n = ti.n
WHERE i.id = ti.item_id AND f.status = 'RECEBIDA' AND f.loc_destino IS NOT NULL;

UPDATE item i SET status = 'TRANSFERIDO'
FROM tr_itens ti JOIN trf f ON f.n = ti.n
WHERE i.id = ti.item_id AND f.status = 'EM_TRANSITO';

-- Termos de transferência (PDF real, uma página)
INSERT INTO documento_transferencia (transferencia_id, origem, nome_arquivo, conteudo, assinatura_recebedor,
                                     assinado_por_id, data_assinatura, enviado_por_id, criado_em, parte, unidade_signataria_id)
SELECT d.id, d.origem,
       'TR-' || extract(year FROM d.d_solic)::int || '-' || to_char(d.id, 'FM000000')
             || CASE WHEN d.origem = 'UPLOAD' THEN '-digitalizado' ELSE '' END || '.pdf',
       convert_to(replace(convert_from(decode(cfg.pdf_b64, 'base64'), 'LATIN1'), 'NNNNNN', to_char(d.id, 'FM000000')), 'LATIN1'),
       CASE WHEN d.assinado THEN decode(cfg.png_b64, 'base64') END,
       CASE WHEN d.assinado THEN d.receb_id END,
       CASE WHEN d.assinado THEN GREATEST(d.d_envio, d.d_receb - interval '15 minutes') END,
       CASE WHEN d.origem = 'UPLOAD' THEN d.receb_id ELSE d.envio_id END,
       CASE WHEN d.origem = 'UPLOAD' THEN GREATEST(d.d_envio, d.d_receb - interval '30 minutes') ELSE d.d_envio END,
       'RECEBEDOR_ENTREGA',
       (SELECT t2.unidade_destino_id FROM transferencia t2 WHERE t2.id = d.id)
FROM (
  SELECT t.id, f.d_solic, f.d_envio, f.d_receb, rc.id AS receb_id, ap.id AS envio_id,
         CASE WHEN f.status = 'RECEBIDA' AND f.r_doc < 0.45 THEN 'UPLOAD' ELSE 'GERADO' END AS origem,
         (f.status = 'RECEBIDA' AND f.r_doc >= 0.45) AS assinado
  FROM trf f
  JOIN transferencia t ON t.seed_n = f.n
  JOIN atores rc ON rc.n = f.receb_n
  JOIN atores ap ON ap.n = f.aprov_n
  WHERE f.status IN ('RECEBIDA','EM_TRANSITO')
) d
CROSS JOIN cfg;

-- Movimentação "Transferência" no histórico de cada item recebido
INSERT INTO movement_history (previous_owner, previous_unit_location, new_owner, new_unit_location, movement_type,
                              name_user, registration_user, movement_date_time, item_id)
SELECT uo.nome, lo.nome, ud.nome, ld.nome, 'Transferência', rc.nome, rc.matricula, f.d_receb, it.item_id
FROM item_transferencia it
JOIN transferencia t ON t.id = it.transferencia_id
JOIN trf f ON f.n = t.seed_n
JOIN unidade_organizacional uo ON uo.id = it.unidade_origem_id
LEFT JOIN localizacao lo ON lo.id = it.localizacao_origem_id
JOIN unidade_organizacional ud ON ud.id = t.unidade_destino_id
JOIN item i ON i.id = it.item_id
LEFT JOIN localizacao ld ON ld.id = i.localizacao_id
JOIN atores rc ON rc.n = f.receb_n
WHERE f.status = 'RECEBIDA';

-- =============================================================================
-- 6. Chamados (20.000 avulsos + os abertos a partir de transferências)
-- =============================================================================
CREATE TEMP TABLE ui AS
SELECT unidade_responsavel_id AS unidade_id, array_agg(id) AS ids FROM item WHERE status <> 'BAIXADO' GROUP BY 1;

CREATE TEMP TABLE tpl (categoria text PRIMARY KEY, titulos text[]);
INSERT INTO tpl VALUES
  ('MANUTENCAO',    ARRAY['Manutenção preventiva do %s','%s apresentando ruído excessivo','%s com defeito intermitente',
                          'Troca de peça do %s','%s precisa de revisão']),
  ('INCIDENTE',     ARRAY['%s não liga','%s parou de funcionar','Tela do %s quebrada','%s superaquecendo','%s reiniciando sozinho']),
  ('SOLICITACAO',   ARRAY['Solicitação de novo equipamento','Pedido de instalação de %s','Configuração de %s para novo colaborador',
                          'Solicitação de acesso à rede','Pedido de equipamento adicional para o setor']),
  ('TRANSFERENCIA', ARRAY['Transferir %s para outra sala','Remanejamento de equipamentos do setor','Envio de %s para outra unidade']),
  ('INVENTARIO',    ARRAY['Contagem física do setor','Divergência no inventário','Atualização de etiquetas patrimoniais',
                          '%s sem etiqueta patrimonial']),
  ('DEVOLUCAO',     ARRAY['Devolução de %s emprestado','Devolução de equipamento ao depósito','Devolução de %s ao fim do projeto']),
  ('PERDA',         ARRAY['Extravio de %s','Furto de %s registrado','%s não localizado na conferência']),
  ('OUTROS',        ARRAY['Dúvida sobre o uso do sistema','Solicitação de relatório patrimonial','Ajuste de cadastro de %s']);

CREATE TEMP TABLE ch0 AS
SELECT g AS n,
       pg_temp.recente(cfg.agora - interval '3 years', cfg.agora - interval '30 minutes') AS abertura,
       random() < 0.55 AS externo,
       1 + floor(random() * ci.total)::int AS cli_n,
       1 + floor(random() * ai.total)::int AS ator_n,
       1 + floor(random() * ai.total)::int AS resp_n,
       random() AS r_unid, random() AS r_item, random() AS r_item2, random() AS r_cat, random() AS r_prio,
       random() AS r_st, random() AS r_resp, random() AS r_tit, random() AS r_det,
       interval '2 hours' + random() * interval '12 days' AS duracao,
       floor(random() * 5)::int AS qtd_coment
FROM generate_series(1, 20000) g CROSS JOIN cfg CROSS JOIN clientes_info ci CROSS JOIN atores_info ai;

CREATE TEMP TABLE ch1 AS
SELECT c.*,
       CASE WHEN c.externo THEN cl.id ELSE sa.id END AS solicitante_id,
       CASE WHEN c.externo THEN cl.unidade_id ELSE us.ids[1 + floor(c.r_unid * cardinality(us.ids))::int] END AS unidade_id,
       ra.id AS resp_cand, ra.nome AS resp_nome, sa.id AS ator_id, sa.nome AS ator_nome
FROM ch0 c
JOIN clientes cl ON cl.n = c.cli_n
JOIN atores sa ON sa.n = c.ator_n
JOIN atores ra ON ra.n = c.resp_n
CROSS JOIN unid_sorteio us;

CREATE TEMP TABLE ch2 AS
SELECT c.*,
       CASE WHEN c.r_item < 0.7 AND ui.ids IS NOT NULL THEN ui.ids[1 + floor(c.r_item2 * cardinality(ui.ids))::int] END AS item_cand,
       CASE WHEN c.r_cat < 0.30 THEN 'MANUTENCAO' WHEN c.r_cat < 0.50 THEN 'INCIDENTE' WHEN c.r_cat < 0.70 THEN 'SOLICITACAO'
            WHEN c.r_cat < 0.78 THEN 'TRANSFERENCIA' WHEN c.r_cat < 0.84 THEN 'INVENTARIO' WHEN c.r_cat < 0.90 THEN 'DEVOLUCAO'
            WHEN c.r_cat < 0.93 THEN 'PERDA' ELSE 'OUTROS' END AS categoria,
       CASE WHEN c.r_prio < 0.25 THEN 'BAIXA' WHEN c.r_prio < 0.65 THEN 'MEDIA' WHEN c.r_prio < 0.90 THEN 'ALTA' ELSE 'CRITICA' END AS prioridade,
       CASE WHEN c.abertura < cfg.agora - interval '60 days' THEN
              CASE WHEN c.r_st < 0.70 THEN 'FECHADO' WHEN c.r_st < 0.80 THEN 'RESOLVIDO' WHEN c.r_st < 0.92 THEN 'CANCELADO'
                   WHEN c.r_st < 0.95 THEN 'AGUARDANDO' WHEN c.r_st < 0.98 THEN 'EM_ANDAMENTO' ELSE 'REABERTO' END
            ELSE
              CASE WHEN c.r_st < 0.28 THEN 'ABERTO' WHEN c.r_st < 0.50 THEN 'EM_ANDAMENTO' WHEN c.r_st < 0.64 THEN 'AGUARDANDO'
                   WHEN c.r_st < 0.76 THEN 'RESOLVIDO' WHEN c.r_st < 0.88 THEN 'FECHADO' WHEN c.r_st < 0.94 THEN 'CANCELADO'
                   ELSE 'REABERTO' END
       END AS status
FROM ch1 c LEFT JOIN ui ON ui.unidade_id = c.unidade_id CROSS JOIN cfg;

CREATE TEMP TABLE chs AS
SELECT z.n, z.abertura, z.solicitante_id, z.unidade_id, z.item_id, z.categoria, z.prioridade, z.status,
       z.resp_id, z.resp_nome, z.fim, z.titulo, z.descricao, z.solucao, z.motivo_enc, z.motivo_reab, z.qtd_coment,
       NULL::int AS transf_n, z.ator_id, z.ator_nome,
       CASE WHEN z.status IN ('FECHADO','CANCELADO') THEN z.fim END AS data_fechamento
FROM (
  SELECT c.n, c.abertura, c.solicitante_id, c.unidade_id, ok.item_id, c.categoria, c.prioridade, c.status,
         CASE WHEN (c.status = 'ABERTO' AND c.r_resp >= 0.25) OR (c.status = 'CANCELADO' AND c.r_resp >= 0.5)
              THEN NULL ELSE c.resp_cand END AS resp_id,
         c.resp_nome,
         CASE WHEN c.status = 'ABERTO' THEN cfg.agora - interval '1 minute'
              ELSE LEAST(c.abertura + c.duracao, cfg.agora - interval '5 minutes') END AS fim,
         upper(left(t0.titulo, 1)) || substr(t0.titulo, 2) AS titulo,
         upper(left(t0.titulo, 1)) || substr(t0.titulo, 2) || '. '
           || p.detalhes_chamado[1 + floor(c.r_det * cardinality(p.detalhes_chamado))::int]
           || CASE WHEN ok.item_id IS NOT NULL THEN ' Patrimônio ' || it.patrimonio || '.' ELSE '' END AS descricao,
         CASE WHEN c.status IN ('RESOLVIDO','FECHADO') THEN pg_temp.pick(p.solucoes) END AS solucao,
         CASE WHEN c.status = 'FECHADO' THEN pg_temp.pick(p.encerramento_fechado)
              WHEN c.status = 'CANCELADO' THEN pg_temp.pick(p.encerramento_cancelado) END AS motivo_enc,
         CASE WHEN c.status = 'REABERTO' THEN pg_temp.pick(p.motivos_reabertura) END AS motivo_reab,
         c.qtd_coment, c.ator_id, c.ator_nome
  FROM ch2 c
  LEFT JOIN item it ON it.id = c.item_cand
  CROSS JOIN LATERAL (SELECT CASE WHEN it.data_aquisicao < c.abertura::date THEN it.id END AS item_id) ok
  JOIN tpl ON tpl.categoria = c.categoria
  CROSS JOIN LATERAL (SELECT format(tpl.titulos[1 + floor(c.r_tit * cardinality(tpl.titulos))::int],
                                    CASE WHEN ok.item_id IS NOT NULL THEN it.marca || ' ' || it.modelo ELSE 'equipamento' END) AS titulo) t0
  CROSS JOIN cfg CROSS JOIN pool p
) z;

-- Chamados que deram origem a transferências (cerca de 9% das transferências)
INSERT INTO chs (n, abertura, solicitante_id, unidade_id, item_id, categoria, prioridade, status, resp_id, resp_nome, fim,
                 titulo, descricao, solucao, motivo_enc, motivo_reab, qtd_coment, transf_n, ator_id, ator_nome, data_fechamento)
SELECT k.n, k.abertura, k.solicitante_id, k.unidade_id, k.item_id, k.categoria, k.prioridade, k.status, k.resp_id, k.resp_nome,
       k.fim, k.titulo, k.descricao,
       CASE WHEN k.status IN ('RESOLVIDO','FECHADO') THEN 'Equipamentos transferidos conforme solicitado.' END,
       CASE WHEN k.status = 'FECHADO' THEN 'Atendimento concluído'
            WHEN k.status = 'CANCELADO' THEN 'Transferência não realizada: ' || coalesce(k.motivo_canc, 'cancelada') END,
       NULL, k.qtd_coment, k.transf_n, k.resp_id, k.resp_nome,
       CASE WHEN k.status IN ('FECHADO','CANCELADO') THEN k.fim END
FROM (
  SELECT 100000 + f.n AS n,
         f.d_solic - (interval '1 hour' + random() * interval '3 days') AS abertura,
         s.id AS solicitante_id,
         CASE WHEN f.status = 'RECEBIDA' THEN f.outra ELSE f.ancora END AS unidade_id,
         (SELECT min(ti.item_id) FROM tr_itens ti WHERE ti.n = f.n) AS item_id,
         CASE WHEN random() < 0.7 THEN 'TRANSFERENCIA' ELSE 'MANUTENCAO' END AS categoria,
         pg_temp.pick(ARRAY['BAIXA','MEDIA','MEDIA','ALTA','CRITICA']) AS prioridade,
         CASE WHEN f.status = 'RECEBIDA' THEN CASE WHEN random() < 0.75 THEN 'FECHADO' ELSE 'RESOLVIDO' END
              WHEN f.status IN ('RECUSADA','CANCELADA') THEN CASE WHEN random() < 0.6 THEN 'CANCELADO' ELSE 'FECHADO' END
              ELSE 'EM_ANDAMENTO' END AS status,
         ap.id AS resp_id, ap.nome AS resp_nome,
         CASE WHEN f.classe = 'ABERTA' THEN cfg.agora - interval '1 minute'
              ELSE LEAST(coalesce(f.d_receb, f.d_canc, f.d_aprov, f.d_solic) + interval '1 hour' + random() * interval '2 days',
                         cfg.agora - interval '5 minutes') END AS fim,
         'Transferência de equipamentos para ' || ud.nome AS titulo,
         'Solicito a movimentação de ' || f.qtd_real || ' item(ns) para ' || ud.nome || '. ' || f.motivo || '.' AS descricao,
         floor(random() * 3)::int AS qtd_coment,
         f.n AS transf_n, f.motivo_canc
  FROM trf f
  JOIN atores s ON s.n = f.sol_n
  JOIN atores ap ON ap.n = f.aprov_n
  JOIN unidade_organizacional ud ON ud.id = f.destino
  CROSS JOIN cfg
  WHERE random() < 0.09
) k;

ALTER TABLE chamado ADD COLUMN seed_n int;

INSERT INTO chamado (titulo, descricao, prioridade, categoria, status, solicitante_id, responsavel_id, item_id, unidade_id,
                     data_abertura, data_fechamento, solucao, motivo_encerramento, seed_n)
SELECT titulo, descricao, prioridade, categoria, status, solicitante_id, resp_id, item_id, unidade_id,
       abertura, data_fechamento, solucao, motivo_enc, n
FROM chs ORDER BY abertura;

UPDATE transferencia t SET chamado_id = c.id
FROM chs s JOIN chamado c ON c.seed_n = s.n
WHERE s.transf_n IS NOT NULL AND t.seed_n = s.transf_n;

-- Linha do tempo: mudanças de status
CREATE TEMP TABLE caminho (status text, passo int, total int, de text, para text);
INSERT INTO caminho VALUES
  ('EM_ANDAMENTO',1,1,'ABERTO','EM_ANDAMENTO'),
  ('AGUARDANDO',1,2,'ABERTO','EM_ANDAMENTO'), ('AGUARDANDO',2,2,'EM_ANDAMENTO','AGUARDANDO'),
  ('RESOLVIDO',1,2,'ABERTO','EM_ANDAMENTO'), ('RESOLVIDO',2,2,'EM_ANDAMENTO','RESOLVIDO'),
  ('FECHADO',1,3,'ABERTO','EM_ANDAMENTO'), ('FECHADO',2,3,'EM_ANDAMENTO','RESOLVIDO'), ('FECHADO',3,3,'RESOLVIDO','FECHADO'),
  ('CANCELADO',1,1,'ABERTO','CANCELADO'),
  ('REABERTO',1,3,'ABERTO','EM_ANDAMENTO'), ('REABERTO',2,3,'EM_ANDAMENTO','RESOLVIDO'), ('REABERTO',3,3,'RESOLVIDO','REABERTO');

CREATE TEMP TABLE ch_eventos AS
SELECT c.id AS chamado_id, coalesce(s.resp_id, s.ator_id) AS autor_id,
       'Status alterado de ' || k.de || ' para ' || k.para AS texto,
       s.abertura + (s.fim - s.abertura) * (k.passo::float8 / k.total) AS quando,
       k.de, k.para
FROM chs s JOIN chamado c ON c.seed_n = s.n JOIN caminho k ON k.status = s.status;

INSERT INTO comentario_chamado (chamado_id, autor_id, texto, tipo, data_hora)
SELECT chamado_id, autor_id, texto, 'MUDANCA_STATUS', quando FROM ch_eventos;

-- Atribuição ao responsável
INSERT INTO comentario_chamado (chamado_id, autor_id, texto, tipo, data_hora)
SELECT c.id, s.ator_id, 'Atribuído a ' || s.resp_nome, 'MUDANCA_STATUS',
       s.abertura + (s.fim - s.abertura) * (CASE WHEN s.status = 'ABERTO' THEN 0.5 ELSE 0.1 END)::float8
FROM chs s JOIN chamado c ON c.seed_n = s.n
WHERE s.resp_id IS NOT NULL;

-- Motivo da reabertura
INSERT INTO comentario_chamado (chamado_id, autor_id, texto, tipo, data_hora)
SELECT c.id, s.solicitante_id, 'Motivo da reabertura: ' || s.motivo_reab, 'MUDANCA_STATUS', s.fim
FROM chs s JOIN chamado c ON c.seed_n = s.n
WHERE s.status = 'REABERTO';

-- Anotações das transferências originadas no chamado
INSERT INTO comentario_chamado (chamado_id, autor_id, texto, tipo, data_hora)
SELECT c.id, t.solicitante_id,
       'Transferência #' || t.id || ' aberta a partir deste chamado por ' || us.name || ' ' || us.last_name || '.',
       'MUDANCA_STATUS', t.data_solicitacao
FROM transferencia t JOIN chamado c ON c.id = t.chamado_id JOIN users us ON us.id = t.solicitante_id
WHERE t.seed_n IS NOT NULL;

INSERT INTO comentario_chamado (chamado_id, autor_id, texto, tipo, data_hora)
SELECT c.id, t.responsavel_recebimento_id,
       'Transferência #' || t.id || ' recebida por ' || ur.name || ' ' || ur.last_name
         || '. Termo assinado anexado ao chamado: ' || d.nome_arquivo || '.',
       'MUDANCA_STATUS', t.data_recebimento
FROM transferencia t
JOIN chamado c ON c.id = t.chamado_id
JOIN users ur ON ur.id = t.responsavel_recebimento_id
JOIN documento_transferencia d ON d.transferencia_id = t.id
WHERE t.seed_n IS NOT NULL AND t.status = 'RECEBIDA';

-- Comentários livres de solicitante e técnico
INSERT INTO comentario_chamado (chamado_id, autor_id, texto, tipo, data_hora)
SELECT c.id,
       CASE WHEN g % 2 = 1 OR s.resp_id IS NULL THEN s.solicitante_id ELSE s.resp_id END,
       CASE WHEN g % 2 = 1 OR s.resp_id IS NULL THEN pg_temp.pick(p.coment_solicitante) ELSE pg_temp.pick(p.coment_tecnico) END,
       'COMENTARIO',
       pg_temp.entre(s.abertura + interval '5 minutes', s.fim)
FROM chs s
JOIN chamado c ON c.seed_n = s.n
CROSS JOIN pool p
CROSS JOIN LATERAL generate_series(1, s.qtd_coment) g;

-- Favoritos
INSERT INTO chamado_favorito (usuario_id, chamado_id, criado_em)
SELECT a.id, f.id, pg_temp.entre(f.data_abertura, cfg.agora - interval '1 minute')
FROM (SELECT c.id, c.data_abertura, 1 + floor(random() * ai.total)::int AS ator_n
      FROM chamado c CROSS JOIN atores_info ai
      WHERE c.seed_n IS NOT NULL AND c.status NOT IN ('FECHADO','CANCELADO') AND random() < 0.15) f
JOIN atores a ON a.n = f.ator_n
CROSS JOIN cfg
ON CONFLICT DO NOTHING;

INSERT INTO chamado_favorito (usuario_id, chamado_id, criado_em)
SELECT c.solicitante_id, c.id, pg_temp.entre(c.data_abertura, cfg.agora - interval '1 minute')
FROM chamado c JOIN users u ON u.id = c.solicitante_id CROSS JOIN cfg
WHERE c.seed_n IS NOT NULL AND u.user_role = 'USER' AND random() < 0.2
ON CONFLICT DO NOTHING;

-- =============================================================================
-- 7. Histórico de alterações dos itens
-- =============================================================================
INSERT INTO item_change (patrimony_item, attribute_name, old_value, new_value, user_registration, user_name, change_date_time)
SELECT c.patrimonio, c.atributo,
       CASE c.atributo
         WHEN 'Status' THEN CASE c.status_ref WHEN 'ATIVO' THEN c.status_antigo ELSE 'ATIVO' END
         WHEN 'Condição' THEN CASE c.condicao WHEN 'NOVO' THEN 'BOM' WHEN 'BOM' THEN 'NOVO' WHEN 'REGULAR' THEN 'BOM'
                                              WHEN 'DANIFICADO' THEN 'REGULAR' ELSE 'DANIFICADO' END
         WHEN 'Localização' THEN c.outro_local
         WHEN 'Unidade Responsável' THEN c.outra_unid
         WHEN 'Descrição' THEN c.desc_antiga
         WHEN 'Fornecedor' THEN c.outro_fornecedor
         WHEN 'Valor de Aquisição' THEN to_char(round(c.valor * (0.8 + c.r_val * 0.4)::numeric, 2), 'FM9999999990.00')
         WHEN 'Número de Série' THEN 'SN' || upper(substr(md5(c.patrimonio || c.g), 1, 8))
         WHEN 'Responsável Atual' THEN CASE WHEN c.responsavel IS NULL THEN c.pessoa ELSE 'Nenhum' END
         WHEN 'Marca' THEN upper(c.marca)
         WHEN 'Modelo' THEN lower(c.modelo)
         ELSE to_char(c.data_aquisicao + (1 + floor(c.r_val * 60))::int, 'YYYY-MM-DD')
       END,
       CASE c.atributo
         WHEN 'Status' THEN c.status_ref
         WHEN 'Condição' THEN c.condicao
         WHEN 'Localização' THEN coalesce(c.loc_nome, 'Não definida')
         WHEN 'Unidade Responsável' THEN c.unid_nome
         WHEN 'Descrição' THEN coalesce(c.descricao, 'Equipamento patrimoniado')
         WHEN 'Fornecedor' THEN c.fornecedor
         WHEN 'Valor de Aquisição' THEN to_char(c.valor, 'FM9999999990.00')
         WHEN 'Número de Série' THEN coalesce(c.numero_serie, 'Não informado')
         WHEN 'Responsável Atual' THEN coalesce(c.responsavel, 'Nenhum')
         WHEN 'Marca' THEN c.marca
         WHEN 'Modelo' THEN c.modelo
         ELSE to_char(c.data_aquisicao, 'YYYY-MM-DD')
       END,
       a.matricula, a.nome, c.quando
FROM (
  SELECT i.patrimonio, i.marca, i.modelo, i.fornecedor, i.valor_aquisicao AS valor, i.numero_serie, i.descricao,
         i.condicao, i.data_aquisicao, i.responsavel_atual AS responsavel, u.nome AS unid_nome, l.nome AS loc_nome, g,
         CASE WHEN i.status IN ('BAIXADO','TRANSFERIDO') THEN 'ATIVO' ELSE i.status END AS status_ref,
         CASE r.a WHEN 0 THEN 'REGISTRADO' ELSE 'MANUTENCAO' END AS status_antigo,
         CASE WHEN r.x < 0.25 THEN 'Localização' WHEN r.x < 0.45 THEN 'Status' WHEN r.x < 0.62 THEN 'Condição'
              WHEN r.x < 0.72 THEN 'Descrição' WHEN r.x < 0.80 THEN 'Responsável Atual' WHEN r.x < 0.86 THEN 'Unidade Responsável'
              WHEN r.x < 0.90 THEN 'Fornecedor' WHEN r.x < 0.94 THEN 'Valor de Aquisição' WHEN r.x < 0.97 THEN 'Número de Série'
              WHEN r.x < 0.98 THEN 'Marca' WHEN r.x < 0.99 THEN 'Modelo' ELSE 'Data de Aquisição' END AS atributo,
         pg_temp.pick(p.locais) AS outro_local,
         pg_temp.pick(sa.nomes) AS outra_unid,
         pg_temp.pick(p.fornecedores) AS outro_fornecedor,
         pg_temp.pick(ARRAY['Sem descrição','Equipamento de uso geral','Item cadastrado via planilha']) AS desc_antiga,
         pg_temp.pick(p.nomes) || ' ' || pg_temp.pick(p.sobrenomes) AS pessoa,
         r.v AS r_val,
         pg_temp.entre(i.data_aquisicao::timestamp + interval '1 day', coalesce(i.data_baixa, cfg.agora) - interval '1 hour') AS quando,
         1 + floor(random() * ai.total)::int AS ator_n
  FROM (SELECT it.*, 1 + floor(random() * 5)::int AS qtd FROM item it
        WHERE it.patrimonio ~ '^PAT-[0-9]{6}$' AND random() < 0.55) i
  JOIN unidade_organizacional u ON u.id = i.unidade_responsavel_id
  LEFT JOIN localizacao l ON l.id = i.localizacao_id
  CROSS JOIN LATERAL generate_series(1, i.qtd) g
  CROSS JOIN LATERAL (SELECT random() AS x, floor(random() * 2)::int AS a, random() AS v WHERE g IS NOT NULL) r
  CROSS JOIN pool p CROSS JOIN su_arr sa CROSS JOIN cfg CROSS JOIN atores_info ai
) c
JOIN atores a ON a.n = c.ator_n;

-- =============================================================================
-- 8. Histórico de movimentações dos itens
-- =============================================================================
INSERT INTO movement_history (previous_owner, previous_unit_location, new_owner, new_unit_location, movement_type,
                              name_user, registration_user, movement_date_time, item_id)
SELECT CASE m.tipo
         WHEN 'Alteração de localização' THEN m.unid_nome
         WHEN 'Alteração de unidade' THEN m.outra_unid
         WHEN 'Alteração de unidade e localização' THEN m.outra_unid
         WHEN 'Retorno de manutenção' THEN 'Manutenção'
         WHEN 'Devolução' THEN m.pessoa
         ELSE m.posicao END,
       CASE WHEN m.tipo IN ('Alteração de localização','Alteração de unidade e localização') THEN m.outro_local
            WHEN m.tipo = 'Alteração de unidade' THEN m.loc_nome END,
       CASE m.tipo
         WHEN 'Entrada em manutenção' THEN 'Manutenção'
         WHEN 'Retorno de manutenção' THEN m.posicao
         WHEN 'Atribuição' THEN m.pessoa
         WHEN 'Empréstimo' THEN m.pessoa
         WHEN 'Devolução' THEN m.posicao
         ELSE m.unid_nome END,
       CASE WHEN m.tipo LIKE 'Alteração%' THEN m.loc_nome END,
       m.tipo, a.nome, a.matricula, m.quando, m.item_id
FROM (
  SELECT i.id AS item_id, u.nome AS unid_nome, l.nome AS loc_nome,
         CASE WHEN l.nome IS NOT NULL THEN u.nome || ' · ' || l.nome ELSE u.nome END AS posicao,
         pg_temp.pick(p.locais) AS outro_local,
         pg_temp.pick(sa.nomes) AS outra_unid,
         pg_temp.pick(p.nomes) || ' ' || pg_temp.pick(p.sobrenomes) AS pessoa,
         CASE WHEN r.x < 0.35 THEN 'Alteração de localização' WHEN r.x < 0.43 THEN 'Alteração de unidade'
              WHEN r.x < 0.53 THEN 'Alteração de unidade e localização' WHEN r.x < 0.65 THEN 'Entrada em manutenção'
              WHEN r.x < 0.75 THEN 'Retorno de manutenção' WHEN r.x < 0.87 THEN 'Atribuição'
              WHEN r.x < 0.93 THEN 'Empréstimo' ELSE 'Devolução' END AS tipo,
         pg_temp.entre(i.data_aquisicao::timestamp + interval '1 day', coalesce(i.data_baixa, cfg.agora - interval '30 days')) AS quando,
         1 + floor(random() * ai.total)::int AS ator_n
  FROM (SELECT it.*, 1 + floor(random() * 4)::int AS qtd FROM item it
        WHERE it.patrimonio ~ '^PAT-[0-9]{6}$' AND random() < 0.65) i
  JOIN unidade_organizacional u ON u.id = i.unidade_responsavel_id
  LEFT JOIN localizacao l ON l.id = i.localizacao_id
  CROSS JOIN LATERAL generate_series(1, i.qtd) g
  CROSS JOIN LATERAL (SELECT random() AS x WHERE g IS NOT NULL) r
  CROSS JOIN pool p CROSS JOIN su_arr sa CROSS JOIN cfg CROSS JOIN atores_info ai
) m
JOIN atores a ON a.n = m.ator_n;

-- Entrada em manutenção recente dos itens que estão em manutenção agora
INSERT INTO movement_history (previous_owner, previous_unit_location, new_owner, new_unit_location, movement_type,
                              name_user, registration_user, movement_date_time, item_id)
SELECT m.posicao, NULL, 'Manutenção', NULL, 'Entrada em manutenção', a.nome, a.matricula, m.quando, m.id
FROM (
  SELECT i.id, CASE WHEN l.nome IS NOT NULL THEN u.nome || ' · ' || l.nome ELSE u.nome END AS posicao,
         pg_temp.entre(cfg.agora - interval '25 days', cfg.agora - interval '1 hour') AS quando,
         1 + floor(random() * ai.total)::int AS ator_n
  FROM item i
  JOIN unidade_organizacional u ON u.id = i.unidade_responsavel_id
  LEFT JOIN localizacao l ON l.id = i.localizacao_id
  CROSS JOIN cfg CROSS JOIN atores_info ai
  WHERE i.patrimonio ~ '^PAT-[0-9]{6}$' AND i.status = 'MANUTENCAO'
) m
JOIN atores a ON a.n = m.ator_n;

-- Atribuição/empréstimo que deixou o item com o responsável atual
CREATE TEMP TABLE posse AS
SELECT i.id, i.patrimonio, i.responsavel_atual,
       CASE WHEN i.emprestimo_data IS NOT NULL THEN 'Empréstimo' ELSE 'Atribuição' END AS tipo,
       coalesce(i.emprestimo_data, pg_temp.entre(cfg.agora - interval '120 days', cfg.agora - interval '1 day')) AS quando,
       CASE WHEN l.nome IS NOT NULL THEN u.nome || ' · ' || l.nome ELSE u.nome END AS posicao,
       1 + floor(random() * ai.total)::int AS ator_n
FROM item i
JOIN unidade_organizacional u ON u.id = i.unidade_responsavel_id
LEFT JOIN localizacao l ON l.id = i.localizacao_id
CROSS JOIN cfg CROSS JOIN atores_info ai
WHERE i.patrimonio ~ '^PAT-[0-9]{6}$' AND i.responsavel_atual IS NOT NULL;

INSERT INTO movement_history (previous_owner, previous_unit_location, new_owner, new_unit_location, movement_type,
                              name_user, registration_user, movement_date_time, item_id)
SELECT ps.posicao, NULL, ps.responsavel_atual, NULL, ps.tipo, a.nome, a.matricula, ps.quando, ps.id
FROM posse ps JOIN atores a ON a.n = ps.ator_n;

INSERT INTO item_change (patrimony_item, attribute_name, old_value, new_value, user_registration, user_name, change_date_time)
SELECT ps.patrimonio, 'Responsável Atual', 'Nenhum', ps.responsavel_atual, a.matricula, a.nome, ps.quando
FROM posse ps JOIN atores a ON a.n = ps.ator_n;

-- =============================================================================
-- 9. Trilha de auditoria
-- =============================================================================
-- Estrutura e cadastros básicos (feitos pelo administrador na implantação)
INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'UnidadeOrganizacional', su.id, 'CRIACAO', adm.id, adm.matricula, adm.nome, NULL, su.nome,
       'Unidade organizacional criada: ' || su.nome,
       cfg.agora - interval '3 years' - interval '30 days' + random() * interval '20 days'
FROM su CROSS JOIN adm CROSS JOIN cfg;

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Localizacao', l.id, 'CRIACAO', adm.id, adm.matricula, adm.nome, NULL, l.nome,
       'Localização criada: ' || l.nome,
       cfg.agora - interval '3 years' - interval '10 days' + random() * interval '9 days'
FROM localizacao l CROSS JOIN adm CROSS JOIN cfg;

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'CategoriaItem', c.id, 'CRIACAO', adm.id, adm.matricula, adm.nome, NULL, c.nome,
       'Categoria de item criada: ' || c.nome,
       cfg.agora - interval '3 years' - interval '40 days' + random() * interval '9 days'
FROM categoria_item c CROSS JOIN adm CROSS JOIN cfg;

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Users', u.id, 'CRIACAO', adm.id, adm.matricula, adm.nome, NULL, u.user_role,
       'Usuário cadastrado: ' || u.registration_number, u.created_at
FROM users u CROSS JOIN adm
WHERE u.registration_number ~ '^(adm|op|user)[0-9]{3}$' AND u.id <> adm.id;

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Users', u.id, 'INATIVACAO', r.id, r.registration_number, r.name || ' ' || r.last_name, 'ATIVO', 'INATIVO',
       'Usuário inativado: ' || u.registration_number || ' (motivo: ' || h.motivo || ')', h.data_hora
FROM historico_inativacao_usuario h
JOIN users u ON u.registration_number = h.matricula_usuario_inativado
JOIN users r ON r.registration_number = h.matricula_responsavel;

-- Itens
INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Item', x.id, 'CRIACAO', a.id, a.matricula, a.nome, NULL, x.patrimonio, 'Item cadastrado: ' || x.patrimonio, x.quando
FROM (SELECT i.id, i.patrimonio,
             LEAST(i.data_aquisicao::timestamp + interval '8 hours' + random() * interval '10 days', cfg.agora - interval '1 minute') AS quando,
             1 + floor(random() * ai.total)::int AS ator_n
      FROM item i CROSS JOIN cfg CROSS JOIN atores_info ai WHERE i.patrimonio ~ '^PAT-[0-9]{6}$') x
JOIN atores a ON a.n = x.ator_n;

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Item', i.id, 'ATUALIZACAO', a.id, a.matricula, a.nome, NULL, NULL, 'Item atualizado: ' || i.patrimonio, ch.change_date_time
FROM item_change ch
JOIN item i ON i.patrimonio = ch.patrimony_item
JOIN atores a ON a.matricula = ch.user_registration
WHERE i.patrimonio ~ '^PAT-[0-9]{6}$' AND ch.attribute_name <> 'Responsável Atual';

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Item', ps.id, 'ATUALIZACAO', a.id, a.matricula, a.nome, NULL, ps.responsavel_atual,
       ps.tipo || ' do item ' || ps.patrimonio || ' para ' || ps.responsavel_atual, ps.quando
FROM posse ps JOIN atores a ON a.n = ps.ator_n;

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Item', i.id, 'BAIXA', a.id, a.matricula, a.nome, 'ATIVO', 'BAIXADO',
       'Item baixado: ' || i.patrimonio || ' (motivo: ' || i.motivo_baixa || ')', i.data_baixa
FROM item i JOIN atores a ON a.matricula = i.usuario_baixa
WHERE i.patrimonio ~ '^PAT-[0-9]{6}$' AND i.status = 'BAIXADO';

-- Transferências
INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Transferencia', t.id, e.acao, a.id, a.matricula, a.nome, e.anterior, e.novo, e.descricao, e.quando
FROM trf f
JOIN transferencia t ON t.seed_n = f.n
CROSS JOIN LATERAL (VALUES
  (TRUE, 'CRIACAO', f.sol_n, NULL, 'SOLICITADA', 'Transferência solicitada com ' || f.qtd_real || ' item(ns)', f.d_solic),
  (f.d_aprov IS NOT NULL AND f.status <> 'RECUSADA', 'MUDANCA_STATUS', f.aprov_n, 'SOLICITADA', 'APROVADA', 'Transferência aprovada', f.d_aprov),
  (f.status = 'RECUSADA', 'MUDANCA_STATUS', f.aprov_n, 'SOLICITADA', 'RECUSADA', 'Transferência recusada: ' || f.motivo_canc, f.d_aprov),
  (f.d_envio IS NOT NULL, 'MUDANCA_STATUS', f.aprov_n, 'APROVADA', 'EM_TRANSITO', 'Transferência enviada', f.d_envio),
  (f.status = 'RECEBIDA', 'TRANSFERENCIA', f.receb_n, 'EM_TRANSITO', 'RECEBIDA', 'Transferência recebida', f.d_receb),
  (f.status = 'CANCELADA', 'MUDANCA_STATUS', f.sol_n,
     CASE f.etapa WHEN 1 THEN 'SOLICITADA' WHEN 2 THEN 'APROVADA' ELSE 'EM_TRANSITO' END, 'CANCELADA',
     'Transferência cancelada: ' || f.motivo_canc, f.d_canc)
) e(incluir, acao, ator_n, anterior, novo, descricao, quando)
JOIN atores a ON a.n = e.ator_n
WHERE e.incluir;

-- Chamados
INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Chamado', c.id, 'CRIACAO', u.id, u.registration_number, u.name || ' ' || u.last_name, NULL, 'ABERTO',
       'Chamado aberto: ' || c.titulo, c.data_abertura
FROM chamado c JOIN users u ON u.id = c.solicitante_id
WHERE c.seed_n IS NOT NULL;

INSERT INTO evento_auditoria (tipo_entidade, entidade_id, acao, ator_id, ator_matricula, ator_nome, valor_anterior, valor_novo, descricao, data_hora)
SELECT 'Chamado', e.chamado_id, 'MUDANCA_STATUS', u.id, u.registration_number, u.name || ' ' || u.last_name, e.de, e.para,
       'Chamado #' || e.chamado_id || ': ' || e.de || ' -> ' || e.para, e.quando
FROM ch_eventos e JOIN users u ON u.id = e.autor_id;

-- =============================================================================
-- Limpeza
-- =============================================================================
ALTER TABLE transferencia DROP COLUMN seed_n;
ALTER TABLE chamado DROP COLUMN seed_n;

COMMIT;

ANALYZE;

SELECT 'unidades organizacionais' AS tabela, count(*) AS registros FROM unidade_organizacional
UNION ALL SELECT 'localizações', count(*) FROM localizacao
UNION ALL SELECT 'categorias', count(*) FROM categoria_item
UNION ALL SELECT 'usuários', count(*) FROM users
UNION ALL SELECT 'itens', count(*) FROM item
UNION ALL SELECT 'histórico de movimentações', count(*) FROM movement_history
UNION ALL SELECT 'histórico de alterações', count(*) FROM item_change
UNION ALL SELECT 'transferências', count(*) FROM transferencia
UNION ALL SELECT 'itens em transferências', count(*) FROM item_transferencia
UNION ALL SELECT 'termos de transferência', count(*) FROM documento_transferencia
UNION ALL SELECT 'chamados', count(*) FROM chamado
UNION ALL SELECT 'comentários de chamados', count(*) FROM comentario_chamado
UNION ALL SELECT 'chamados favoritados', count(*) FROM chamado_favorito
UNION ALL SELECT 'eventos de auditoria', count(*) FROM evento_auditoria
UNION ALL SELECT 'inativações de usuário', count(*) FROM historico_inativacao_usuario;
