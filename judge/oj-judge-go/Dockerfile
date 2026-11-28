FROM golang:1.23-alpine@sha256:383395b794dffa5b53012a212365d40c8e37109a626ca30d6151c8348d380b5f AS build
WORKDIR /workspace
RUN apk add --no-cache git
COPY go.mod go.sum .
RUN go mod download
COPY . .
RUN go build -o /out/oj-judge ./cmd/judge

FROM alpine:3.21@sha256:48b0309ca019d89d40f670aa1bc06e426dc0931948452e8491e3d65087abc07d
RUN apk add --no-cache docker-cli tzdata
WORKDIR /app
COPY --from=build /out/oj-judge /app/oj-judge
COPY sandboxes /app/sandboxes
ENTRYPOINT ["/app/oj-judge"]

