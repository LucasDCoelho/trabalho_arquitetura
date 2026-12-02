# Deploy do servidor no Render + APK por QR code

Objetivo: o APK baixado pelo QR code (celular de verdade, fora do emulador) falar com uma API pública em HTTPS.

## Por que Render
- Usa o `Dockerfile` e o perfil `prod` que já existem (Postgres + Flyway); nada muda na arquitetura.
- HTTPS pronto em `*.onrender.com`, então o `network_security_config.xml` do Android não precisa liberar HTTP.
- Plano free: o serviço **dorme após 15 min** sem tráfego e o **Postgres grátis expira em 30 dias**. Serve para a apresentação; não serve como produção.

## Peças no repositório
| Arquivo | Papel |
|---|---|
| `render.yaml` | Blueprint: serviço web Docker (branch `migracao-jogo`) + Postgres 17, região `virginia` |
| `ServidorApplication` + `UrlBancoDados` | O Render entrega `postgresql://usuario:senha@host/banco`; convertemos para `jdbc:postgresql://host/banco`. URL já em JDBC (docker-compose) não é tocada |
| `docs/api/missao-marte.http` | Roteiro da API para demonstrar (cadastro → login → partida → ranking → erro → logout) |
| `docs/qrcode-apk.png` / `.svg` | QR para `https://github.com/LucasDCoelho/trabalho_arquitetura/releases/latest/download/missao-marte.apk` |

## Passo a passo (operador)
1. Fazer push da branch `migracao-jogo` com o `render.yaml`.
2. Render → **New → Blueprint** → conectar o GitHub → escolher este repositório → **Apply**. Ele cria `missao-marte-banco` e `missao-marte-servidor`.
3. Esperar o deploy ficar *Live* (o primeiro build leva alguns minutos). Conferir `https://<servico>.onrender.com/actuator/health` → `{"status":"UP"}`.
4. Gerar o APK apontando para essa URL (sem barra no fim):
   ```powershell
   .\gradlew android:assembleDebug -Pmissaomarte.servidor=https://<servico>.onrender.com
   ```
5. Renomear `android/build/outputs/apk/debug/android-debug.apk` para **`missao-marte.apk`** (o QR depende desse nome exato).
6. GitHub → Releases → **Draft a new release** → tag (ex.: `v0.4.0`) → anexar `missao-marte.apk` → **Publish**. O link `releases/latest/download/...` passa a apontar para ela; o QR não muda em releases futuras.
7. No celular: ler o QR, baixar e permitir "instalar apps de fontes desconhecidas" (é APK debug, sem assinatura de loja).

## Login com Google (opcional)
1. [Google Cloud Console](https://console.cloud.google.com/) → projeto → **Google Auth Platform** → configurar a tela de consentimento (público **Externo**) e publicar o app; em modo de teste, só os e-mails cadastrados entram.
2. **Clientes** → criar cliente do tipo **Aplicativo da Web**. Em *Origens JavaScript autorizadas*: `https://missao-marte-servidor-rtfm.onrender.com`; para testar no PC, também `http://localhost` e `http://localhost:8080`. Não precisa de URI de redirecionamento nem de segredo.
3. Copiar o Client ID para a variável `GOOGLE_CLIENT_ID` do serviço no painel do Render (**Environment**). Em Blueprint que já existe, o Render não pergunta variáveis `sync: false` novas: cadastrar à mão. No PC: `$env:GOOGLE_CLIENT_ID = '...'` antes do `bootRun`.
4. Abrir **Entrar ou criar conta** na página: o botão do Google aparece. Sem a variável, só nome e senha.

A migração `V3` só afrouxa `senha_hash` e acrescenta `google_sub`; as contas atuais não mudam. O APK e o desktop seguem com nome e senha e não abrem conta criada pelo Google.

## Antes da apresentação
- Abrir `/actuator/health` no navegador uns 2 minutos antes: o cliente do jogo espera só 3 s para conectar e 5 s pela resposta, e o Render leva ~1 min para acordar. Sem esse aquecimento, a primeira chamada cai no modo convidado.
- Se o servidor cair, o jogo continua funcionando como convidado (ranking local).

## Fora do escopo
Domínio próprio, plano pago (sem hibernação), rate limit no login, APK release assinado.
