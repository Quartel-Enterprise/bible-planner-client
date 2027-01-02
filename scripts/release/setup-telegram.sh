#!/bin/bash
# Connects the releases' own Telegram bot (docs/release-process.md, "The Telegram message"): asks for its token without
# showing it, finds the chat by a code the owner sends it, sends a first message and saves both as this repository's secrets. Run it again to
# change the bot. With --clipboard (macOS) it takes the token from the clipboard, even inside BotFather's whole message.
set -euo pipefail

repo="Quartel-Enterprise/bible-planner-client"
token_pattern='[0-9]+:[A-Za-z0-9_-]{30,}'
case "${1:-}" in
    --clipboard) token=$(grep -oE "$token_pattern" <<<"$(pbpaste)" | tail -1 || true) ;;
    "")
        read -rsp "Cole a chave do bot das releases (ela não aparece na tela) e aperte Enter: " token
        echo
        ;;
    *)
        echo "Uso: $0 [--clipboard]" >&2
        exit 1
        ;;
esac
if [[ ! "$token" =~ ^${token_pattern}$ ]]; then
    echo "Não encontrei uma chave de bot. Copie de novo do @BotFather e rode outra vez." >&2
    exit 1
fi

# The URL goes through stdin so that the token never shows up in the list of running processes.
telegram() {
    local method=$1
    shift
    printf 'url = "https://api.telegram.org/bot%s/%s"\n' "$token" "$method" | curl -sS --max-time 40 -K - "$@"
}

me=$(telegram getMe || true)
if ! grep -q '"ok":true' <<<"$me"; then
    echo "O Telegram não aceitou essa chave. Copie de novo do @BotFather e rode outra vez." >&2
    exit 1
fi
username=$(grep -oE '"username":"[^"]+"' <<<"$me" | cut -d'"' -f4 || true)

# Forgets the messages already waiting: on a reused bot they may come from another chat.
last=$(grep -oE '"update_id":[0-9]+' <<<"$(telegram 'getUpdates?offset=-1' || true)" | tail -1 | grep -oE '[0-9]+$' || true)
next=$(( ${last:-0} + 1 ))

# Anybody can find a bot and write to it: only the chat that sends this code is the owner's.
code=$(( RANDOM % 9000 + 1000 ))
echo "Agora abra https://t.me/$username, toque em Iniciar e mande este código para ele: $code"
echo "Estou esperando..."
chat_id=""
deadline=$(( SECONDS + 180 ))
while [[ -z "$chat_id" ]] && (( SECONDS < deadline )); do
    updates=$(telegram "getUpdates?offset=$next&timeout=30" || true)
    # A refusal answers at once (a bot with a webhook gets 409): told as it is, not as a message that never came.
    if grep -q '"ok":false' <<<"$updates"; then
        echo "O Telegram não deixou ler as mensagens do bot: $updates" >&2
        echo "Se o bot tem um webhook, apague-o (deleteWebhook) e rode outra vez." >&2
        exit 1
    fi
    # No answer at all comes back at once too, without the long poll's wait.
    if [[ -z "$updates" ]]; then sleep 2; continue; fi
    chat_id=$(jq -r --arg code "$code" '[.result[].message | select(.text == $code) | .chat.id] | last // empty' <<<"$updates")
    next=$(jq -r --argjson next "$next" '[.result[].update_id + 1] | max // $next' <<<"$updates")
done
if [[ -z "$chat_id" ]]; then
    echo "Não recebi o código. Rode outra vez e mande para o bot o código que aparecer." >&2
    exit 1
fi

# Before the secrets are replaced: a bot that can't write to the chat leaves them as they were.
if ! grep -q '"ok":true' <<<"$(telegram sendMessage --data-urlencode "chat_id=$chat_id" \
    --data-urlencode "text=👋 Bot das releases do Bible Planner ligado." || true)"; then
    echo "O bot não conseguiu escrever para você. Nada foi salvo: rode outra vez." >&2
    exit 1
fi
printf '%s' "$token" | gh secret set TELEGRAM_BOT_TOKEN -R "$repo"
printf '%s' "$chat_id" | gh secret set TELEGRAM_CHAT_ID -R "$repo"
# Saved, so the clipboard doesn't need to keep it, unless something else was copied meanwhile.
if [[ "${1:-}" == "--clipboard" && "$(pbpaste)" == *"$token"* ]]; then pbcopy </dev/null; fi
echo "Pronto. As próximas releases avisam por esse bot."
