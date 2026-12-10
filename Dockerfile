
FROM kong:3.9.1

USER root

COPY ./plugins/audience-check /usr/local/share/lua/5.1/kong/plugins/audience-check

ENV KONG_PLUGINS=bundled,audience-check

USER kong
