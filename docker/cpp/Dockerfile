FROM alpine:3.20

RUN apk add --no-cache g++ libstdc++ && addgroup -g 10001 runner && adduser -D -u 10001 -G runner runner
WORKDIR /workspace
USER 10001:10001

CMD ["sh", "-c", "g++ -std=c++17 -O2 -pipe -static -s -o main main.cpp && ./main"]
