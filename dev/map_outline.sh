#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
python map.py 'BlockBehaviour$BlockStateBase' 'MultiBufferSource$BufferSource'
