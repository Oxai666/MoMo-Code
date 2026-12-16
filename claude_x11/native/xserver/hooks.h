#include <stdlib.h>
#pragma once
#include <unistd.h>
#include "../lorie/lorie.h"

// Render-thread hooks; all target mutations are serialized with Renderer::stateLock.
struct ClaudeTarget { long id; ANativeWindow *pending; ANativeWindow *window; EGLSurface surface; int width,height; bool changed; };
struct ClaudeCapture { uint32_t *pixels; int width,height; bool pending,done; };
struct ClaudeSurfaces {
    ClaudeTarget targets[8]{};
    bool dirty = false;
    bool failed = false, ready = false;
    int primary = -1;
    int desktopWidth = 0, desktopHeight = 0;
    uint64_t frames = 0, ahbFrames = 0, uploadFrames = 0, gpuMirrors = 0;
    uint64_t readbacks = 0;
    GLuint mirror = 0;
    int mirrorWidth = 0, mirrorHeight = 0;
    ClaudeCapture capture{};
};
bool claudePending(Renderer *r);
void claudeApplySurfaces(Renderer *r);
void claudeMirror(Renderer *r, LorieBuffer *buffer);
void claudePresent(Renderer *r);
void claudeReleaseSurfaces(Renderer *r);
void claudeCaptureFrame(Renderer *r);
