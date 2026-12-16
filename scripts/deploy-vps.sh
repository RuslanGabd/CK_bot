#!/usr/bin/env bash
# Install as /usr/local/sbin/deploy-ckbot, owned by root, mode 0755.
# Receives the tested Docker image on stdin over a restricted SSH key.
set -Eeuo pipefail
umask 077

exec 9>/run/lock/ckbot-deploy.lock
flock -n 9 || { echo "Another deployment is running"; exit 1; }

env_file=/opt/CK_bot/.env
[[ -s "$env_file" ]] || { echo "Missing or empty $env_file"; exit 1; }
if docker container inspect ckbot-previous >/dev/null 2>&1; then
  echo "ckbot-previous exists; resolve the interrupted deployment first"
  exit 1
fi

old_renamed=0
old_running=false
new_attempted=0
backup_tmp=
rollback() {
  local status=$?
  trap - EXIT
  if [[ -n "$backup_tmp" ]]; then rm -f -- "$backup_tmp" || true; fi
  if (( status != 0 )); then
    echo "Deployment failed; attempting to restore the previous container"
    if (( new_attempted )); then docker rm -f ckbot >/dev/null 2>&1 || true; fi
    if (( old_renamed )); then
      if docker rename ckbot-previous ckbot; then
        if [[ "$old_running" == true ]]; then docker start ckbot || true; fi
      else
        echo "Automatic container restoration failed; inspect Docker on the VPS"
      fi
    fi
  fi
  exit "$status"
}
trap rollback EXIT

# Check existing mounts before changing anything.
if docker container inspect ckbot >/dev/null 2>&1; then
  mounts=$(docker inspect -f '{{range .Mounts}}{{println .Name .Destination}}{{end}}' ckbot)
  grep -Fxq 'ckbot-data /app/data' <<< "$mounts" || { echo "Unexpected data mount; refusing deployment"; exit 1; }
  grep -Fxq 'ckbot-logs /app/logs' <<< "$mounts" || { echo "Unexpected logs mount; refusing deployment"; exit 1; }
  old_running=$(docker inspect -f '{{.State.Running}}' ckbot)
fi

# Load before stopping the old container to minimize downtime.
docker load
image=$(docker image inspect -f '{{.Id}}' ckbot:ci)

if docker container inspect ckbot >/dev/null 2>&1; then
  docker rename ckbot ckbot-previous
  old_renamed=1
  if [[ "$old_running" == true ]]; then docker stop -t 30 ckbot-previous; fi
fi

# Keep one pre-deployment snapshot of SQLite data while the bot is stopped.
if docker volume inspect ckbot-data >/dev/null 2>&1; then
  install -d -m 0700 /var/backups/ckbot
  data_path=$(docker volume inspect -f '{{.Mountpoint}}' ckbot-data)
  backup_tmp=$(mktemp /var/backups/ckbot/.data.XXXXXX)
  tar -C "$data_path" -czf "$backup_tmp" .
  mv -f "$backup_tmp" /var/backups/ckbot/data-before-deploy.tar.gz
  backup_tmp=
fi

new_attempted=1
docker run -d --name ckbot --restart unless-stopped --env-file "$env_file" \
  -v ckbot-data:/app/data -v ckbot-logs:/app/logs "$image"

# Basic stability check, not an end-to-end Telegram test.
for ((i=0; i<6; i++)); do
  sleep 5
  [[ "$(docker inspect -f '{{.State.Running}} {{.RestartCount}}' ckbot)" == 'true 0' ]] || {
    echo "New container stopped or restarted during startup"
    exit 1
  }
done

trap - EXIT
if (( old_renamed )); then
  docker rm ckbot-previous || { echo "New container is running; manually remove ckbot-previous"; exit 1; }
fi
echo "Deployment completed; container remained running for 30 seconds"
