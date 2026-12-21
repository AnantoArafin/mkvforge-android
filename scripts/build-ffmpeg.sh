#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-2.0-or-later
# Copyright (C) 2026 AnantoArafin
#
# Builds the small FFmpeg command line tool that MKV Forge bundles for
# container conversion (for example MP4 to MKV and MKV to MP4).
#
# Only stream copy and text subtitle conversion are enabled. There are no
# encoders for video or audio, so FFmpeg never re-encodes video or audio.
# The build has no GPL or nonfree parts and is licensed under LGPL-2.1-or-later.
#
# Requirements: Android NDK r27 or newer, FFmpeg 7.1 source tree.
# usage: scripts/build-ffmpeg.sh <ffmpeg-source-dir> <ndk-dir> <aarch64-binary-output>

set -euo pipefail

[ "$#" -eq 3 ] || { echo "usage: $0 <ffmpeg-source-dir> <ndk-dir> <output-binary>" >&2; exit 2; }
SRC="$(cd "$1" && pwd)"
NDK="$(cd "$2" && pwd)"
OUT="$3"

API=28
TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
CC="$TOOLCHAIN/bin/aarch64-linux-android${API}-clang"
[ -x "$CC" ] || { echo "error: compiler not found: $CC" >&2; exit 1; }

BUILD_DIR="$(mktemp -d)"
trap 'rm -rf "$BUILD_DIR"' EXIT
cd "$BUILD_DIR"

"$SRC/configure" \
    --prefix="$BUILD_DIR/out" \
    --target-os=android \
    --arch=aarch64 \
    --cpu=armv8-a \
    --enable-cross-compile \
    --cc="$CC" \
    --cxx="$TOOLCHAIN/bin/aarch64-linux-android${API}-clang++" \
    --ar="$TOOLCHAIN/bin/llvm-ar" \
    --nm="$TOOLCHAIN/bin/llvm-nm" \
    --ranlib="$TOOLCHAIN/bin/llvm-ranlib" \
    --strip="$TOOLCHAIN/bin/llvm-strip" \
    --sysroot="$TOOLCHAIN/sysroot" \
    --extra-cflags="-O2 -fPIE" \
    --extra-ldflags="-pie -static -Wl,-z,max-page-size=16384" \
    --disable-shared --enable-static \
    --disable-ffplay --disable-ffprobe \
    --disable-doc --disable-debug --disable-network --disable-autodetect \
    --disable-everything --disable-gpl --disable-nonfree \
    --disable-avdevice --disable-postproc \
    --disable-encoders --disable-decoders --disable-hwaccels --disable-devices \
    --disable-iconv \
    --enable-protocol=file,pipe \
    --enable-demuxer=mov,matroska,mpegts,avi,flv,ogg,mp3,wav,aac,flac,h264,hevc,mpegvideo,mpegps,srt,ass,webvtt,microdvd,subviewer,subviewer1,vplayer,sami,realtext,stl \
    --enable-muxer=mp4,mov,matroska,webm,mpegts,avi,flv,ogg,ipod,adts,srt,ass,webvtt,null \
    --enable-parser=aac,aac_latm,ac3,av1,dca,flac,h263,h264,hevc,mjpeg,mpeg4video,mpegaudio,mpegvideo,opus,vorbis,vp8,vp9 \
    --enable-bsf=aac_adtstoasc,h264_mp4toannexb,hevc_mp4toannexb,extract_extradata,hevc_metadata,h264_metadata,vp9_superframe,vp9_superframe_split,vp9_metadata,av1_frame_merge,av1_frame_split,av1_metadata,setts,mov2textsub,text2movsub \
    --enable-decoder=srt,ass,webvtt,mov_text \
    --enable-encoder=mov_text,srt,ass,webvtt

make -j"$(nproc)" ffmpeg
"$TOOLCHAIN/bin/llvm-strip" -s ffmpeg
mkdir -p "$(dirname "$OUT")"
cp ffmpeg "$OUT"
ls -l "$OUT"
