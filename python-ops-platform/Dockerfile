# NetOps Insight — zero-dependency, tiny image
FROM python:3.12-slim

WORKDIR /app
COPY netops ./netops
COPY examples ./examples

# Run as non-root
RUN useradd --create-home netops && chown -R netops:netops /app
USER netops

ENTRYPOINT ["python", "-m", "netops"]
CMD ["demo", "--output-dir", "/tmp/output"]
