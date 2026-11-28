FROM debian:bookworm-slim
RUN apt-get update \
  && apt-get install -y --no-install-recommends g++ ca-certificates time \
  && rm -rf /var/lib/apt/lists/*
WORKDIR /workspace

