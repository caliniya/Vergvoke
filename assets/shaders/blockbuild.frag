#define HIGHP

#ifdef BLOCKBUILD_TEXTURE_ARRAY
uniform highp sampler2DArray u_texture;
#else
uniform highp sampler2D u_texture;
#endif

uniform vec2 u_texsize;
uniform vec2 u_uv;
uniform vec2 u_uv2;
uniform float u_progress;
uniform float u_time;
uniform float u_alpha;
uniform float u_lineAlpha;
uniform vec2 u_buildDir;

varying vec4 v_color;
varying vec3 v_texCoords;

vec4 sampleRegion(vec2 uv){
    #ifdef BLOCKBUILD_TEXTURE_ARRAY
    return texture(u_texture, vec3(uv, v_texCoords.z));
    #else
    return texture(u_texture, uv);
    #endif
}

vec4 fetchTexel(highp ivec2 pos){
    #ifdef BLOCKBUILD_TEXTURE_ARRAY
    return texelFetch(u_texture, ivec3(pos, int(v_texCoords.z + 0.5)), 0);
    #else
    return texelFetch(u_texture, pos, 0);
    #endif
}

bool differentColor(vec3 rgb, highp ivec2 pos){
    vec4 neighbor = fetchTexel(pos);
    return neighbor.a > 0.1 && any(notEqual(rgb, neighbor.rgb));
}

bool colorBoundary(vec2 uv){
    highp ivec2 first = ivec2(round(u_uv * u_texsize));
    highp ivec2 end = ivec2(round(u_uv2 * u_texsize));
    highp ivec2 pos = ivec2(floor(uv * u_texsize));
    if (any(lessThan(pos, first)) || any(greaterThanEqual(pos, end))) return false;

    vec4 base = fetchTexel(pos);
    if (base.a <= 0.1) return false;

    // 只在色块交界的一侧落线，避免两边各画一遍；不跨出当前贴图。
    return (pos.x + 1 < end.x && differentColor(base.rgb, pos + ivec2(1, 0))) ||
    (pos.y + 1 < end.y && differentColor(base.rgb, pos + ivec2(0, 1)));
}

bool outside(vec2 uv){
    return any(lessThan(uv, u_uv)) || any(greaterThan(uv, u_uv2)) || sampleRegion(uv).a < 0.1;
}

const float outlineWidth = 3.5;
const float detailLineStrength = 0.35;

bool contour(vec2 uv, vec2 texel){
    vec2 step = outlineWidth * texel;
    return outside(uv + vec2(0.0, step.y)) || outside(uv - vec2(0.0, step.y)) ||
    outside(uv + vec2(step.x, 0.0)) || outside(uv - vec2(step.x, 0.0)) ||
    outside(uv + step) || outside(uv - step) ||
    outside(uv + vec2(step.x, -step.y)) || outside(uv + vec2(-step.x, step.y));
}

float easeScan(float phase){
    // Android Material FastOutSlowIn: cubic-bezier(0.4, 0.0, 0.2, 1.0).
    // Solve x(t) = phase, then sample y(t). Blend with linear for a gentle speed change.
    float t = phase;
    for (int i = 0; i < 4; i++){
        float x = t * (1.2 + t * (-1.8 + 1.6 * t));
        float dx = 1.2 + t * (-3.6 + 4.8 * t);
        t = clamp(t - (x - phase) / dx, 0.0, 1.0);
    }
    return mix(phase, smoothstep(0.0, 1.0, t), 0.25);
}

float scanLine(float diagonal, float extent){
    // u_time is in ticks (60 per second). Alternate one fast pass and one slow pass.
    const float fastTicks = 36.0;
    const float slowTicks = 72.0;
    float t = mod(u_time, fastTicks + slowTicks);
    float phase = t < fastTicks ? t / fastTicks : (t - fastTicks) / slowTicks;

    const float halfWidth = 3.0;
    float front = mix(-halfWidth, extent + halfWidth, easeScan(phase));
    return 1.0 - smoothstep(2.0, halfWidth, abs(diagonal - front));
}

void main(){
    vec2 uv = v_texCoords.xy;
    vec4 color = sampleRegion(uv);
    vec2 coords = (uv - u_uv) * u_texsize;
    vec2 size = (u_uv2 - u_uv) * u_texsize;
    // 每张贴图独立投影到左上 → 右下的轴上。
    float diagonal = dot(coords, u_buildDir) - dot(size, min(u_buildDir, vec2(0.0)));
    float extent = dot(size, abs(u_buildDir));
    float behind = extent * u_progress - diagonal;
    bool revealed = u_progress >= 1.0 || (u_progress > 0.0 && behind >= 0.0);
    vec4 result = vec4(color.rgb, revealed ? color.a : 0.0);

    if (color.a > 0.1 && u_lineAlpha > 0.0){
        float coverage = scanLine(diagonal, extent);
        bool progressEdge = revealed && behind <= outlineWidth;
        if (progressEdge || contour(uv, 1.0 / u_texsize)){
            // 沿前沿滚动亮纹，暗段也保留底色，让外轮廓始终连续。
            float stripePos = dot(coords, vec2(u_buildDir.y, -u_buildDir.x));
            bool stripe = mod(u_time / 1.5 + stripePos, 20.0) < 15.0;
            coverage = max(coverage, stripe ? 1.0 : 0.4);
        }
        if (coverage < detailLineStrength && colorBoundary(uv)){
            coverage = detailLineStrength;
        }
        float line = coverage * v_color.a * u_lineAlpha;
        result = revealed ? vec4(mix(color.rgb, v_color.rgb, line), color.a)
        : vec4(v_color.rgb, color.a * line);
    }
    gl_FragColor = result * vec4(1.0, 1.0, 1.0, u_alpha);
}

/* Original effect: outside-in reveal with a bright front and scrolling outline.
   To restore it, comment out the active main() above and uncomment this one.

void main(){
    vec2 uv = v_texCoords.xy;
    vec4 color = sampleRegion(uv);
    vec2 texel = 1.0 / u_texsize;
    vec2 coords = (uv - u_uv) * u_texsize;
    vec2 center = (u_uv2 - u_uv) * u_texsize * 0.5;
    float dst = (abs(center.x - coords.x) + abs(center.y - coords.y)) * 0.5;
    float front = (1.0 - u_progress) * center.x;

    bool stripe = mod(u_time / 1.5 + coords.x + coords.y, 20.0) < 15.0;
    if(color.a > 0.1 && ((stripe && contour(uv, texel)) || (dst <= front && dst + 2.0 > front))){
        color = mix(color, v_color, v_color.a);
    }else if(dst <= front){
        color = vec4(0.0);
    }
    gl_FragColor = color * vec4(1.0, 1.0, 1.0, u_alpha);
}
*/
