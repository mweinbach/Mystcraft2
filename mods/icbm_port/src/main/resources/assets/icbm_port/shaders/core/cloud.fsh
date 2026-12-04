#version 150

// Local coordinates follow the world axes. All rays sample one continuous
// field, including when the camera passes through the column or above the cap.
in vec3 Ray;
out vec4 fragColor;

uniform sampler2D Noise;
uniform sampler2D SceneDepth;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Eye;
uniform float Scale;
uniform float Age;
uniform vec3 Shape;
uniform float Daylight;
uniform float Seed;
uniform vec2 Wind;
uniform vec3 BoundsMin;
uniform vec3 BoundsMax;
uniform vec2 Viewport;
uniform int Steps;

const mat3 turn = mat3(0.00, 0.80, 0.60, -0.80, 0.36, -0.48, -0.60, -0.48, 0.64);
const vec3 sun = vec3(-0.52, 0.80, 0.30);
float height = 1.0, width = 1.0, spread = 0.0, breakup = 0.0;
float rollAmount = 0.0, skirtLoss = 0.0, spillStrength = 0.0;
float lift = 0.0, boil = 0.0, flash = 0.0, skirtRadius = 0.0;
float collar = 0.0, drift = 0.0, cooling = 0.0, fade = 1.0;

float lattice(vec3 p) {
    vec3 cell = floor(p), f = fract(p);
    f = f*f*(3.0-2.0*f);
    vec2 uv = cell.xy + cell.z * vec2(37.0,17.0) + f.xy;
    vec2 n = textureLod(Noise, (uv + 0.5) / 256.0, 0.0).rg;
    return mix(n.x, n.y, f.z)*2.0-1.0;
}

// Trilinear samples of a periodic 3D cellular field. Rounded lobes
// meet in deep creases. The two channels straddle the current Z slice.
float cells(vec3 p) {
    vec3 v = mod(p*8.0,32.0);
    float slice = floor(v.z);
    vec2 tile = vec2(mod(slice,7.0),floor(slice/7.0));
    vec2 n = textureLod(Noise,(tile*33.0+v.xy+0.5)/256.0,0.0).ba;
    return mix(n.x,n.y,fract(v.z))-0.47;
}

float folds(vec3 p, bool fine) {
    float n = 0.55*lattice(p);
    p = turn*p*2.04 + 9.4;
    n += 0.28*lattice(p);
    p = turn*p*2.03 - 6.7;
    n += 0.15*lattice(p);
    if (fine && Steps >= 50) {
        p = turn*p*2.07 + 13.2;
        n += 0.08*lattice(p);
        if (Steps >= 60) {
            p = turn*p*2.08;
            n += 0.041*lattice(p) + 0.023*lattice(turn*p*2.1);
        }
    }
    return n;
}

float joinFields(float a, float b, float k) {
    float h = max(k-abs(a-b),0.0);
    return max(a,b) + 0.25*h*h/k;
}

// Positive inside. The other components carry surface folds, the fraction
// belonging to the hot crown, and a thin veil of condensed vapor.
vec4 field(vec3 p, bool fine) {
    float level = p.y / height;
    float ground = p.y / width;
    float y = (p.y-height) / width;
    float shear = smoothstep(0.0,1.12,level) + breakup*clamp(y*0.47,-0.25,0.30);
    p.xz -= Wind * drift * max(0.0,shear);
    vec3 q = vec3(p.x/width,y,p.z/width);
    float r = length(q.xz);

    // The opening globe rises intact. Only later does its middle flatten
    // and spill over the rim, exposing the darker column below.
    float lip = 0.72*spread;
    float rim = 0.44-length(vec2(r-lip,(y+0.035)*1.14));
    float dome = 0.86-length(vec3(q.x,(y-0.11)*1.55,q.z));
    float cap = mix(0.96-length(q),joinFields(rim,dome,0.20),spread);
    float waist = 0.205 + 0.53*pow(abs(clamp(level,0.0,1.0)-0.46)*1.75,3.0);
    float stem = min(waist-r,min(ground+0.09,-y+0.03)) - 0.85*(1.0-lift);
    // A low skirt rolls out along the ground. It thins before the lifted ash.
    float skirt = 0.145-length(vec2(max(0.0,r-skirtRadius)*0.90,(ground-0.02)*1.38));
    skirt += 0.045*exp(-18.0*(r-skirtRadius)*(r-skirtRadius));
    skirt -= skirtLoss;
    float dust = joinFields(stem,skirt,0.14);
    float body = joinFields(cap,dust,0.14);

    float ring = -2.0;
    if (collar > 0.0) {
        float ringY = (level-0.46-0.00065*Age)*height/width;
        ringY += 0.048*lattice(q*4.0+Seed)+0.065*(r-0.6);
        ring = 0.08-length(vec2((r-0.53-0.001*Age)*0.46,ringY*1.55));
    }
    float outer = max(body,ring*0.5);
    if (outer < -0.53 || ground < -0.28) return vec4(min(outer,ground+0.15),0.0,0.0,0.0);

    // Advect the rim around a horizontal roll. Sample the rising column
    // and the outward-moving dust in their own gradually blended coordinates.
    vec2 crossSection = vec2(r-lip,y);
    float roll = rollAmount*exp(-1.75*dot(crossSection,crossSection))*smoothstep(0.06,0.53,r);
    float c = cos(roll), s = sin(roll);
    vec2 delta = mat2(c,s,-s,c)*crossSection-crossSection;
    vec3 flow = q;
    flow.xz *= 1.0+delta.x/max(r,0.001);
    flow.y += delta.y;
    float column = 1.0-smoothstep(-0.68,-0.25,y);
    float base = column*(1.0-smoothstep(0.12,0.47,ground));
    flow.y += column*(0.55*(height/width-1.28)-0.0018*Age);
    // Near the ground the rolling edge gathers into smaller clumps.
    // Move the skirt out in the horizontal plane without stretching it vertically.
    flow.xz *= 1.0 - 0.11*column*skirtRadius;
    flow.y += 0.065*base*sin(r*11.0-Age*0.026);
    flow += vec3(13.3*Seed,7.7*Seed,31.0*Seed);
    vec3 warp = vec3(lattice(flow*2.4),lattice(flow*2.4+18.1),lattice(flow*2.4-11.4));
    vec3 advected = flow + warp*0.065 - vec3(0.0,Age*0.00065,0.0);
    float grain = folds(advected*7.4,fine);
    float billow = cells(advected*2.85);
    float creases = cells(turn*advected*6.3);
    float n = 0.54*grain + 0.98*billow + (Steps >= 50 ? 0.56 : 0.41)*creases;
    float crown = smoothstep(-0.12,0.12,cap-dust);
    float churn = mix(0.10,0.38,boil);
    float margin = body + (mix(0.30+0.10*base,churn,crown)+0.30*breakup)*n + 0.08*warp.x*boil;
    margin -= breakup*(0.32+0.14*column);
    margin = min(margin,ground+0.17);
    ring += 0.19*n + 0.085*warp.y - 0.17*(1.0-collar);
    float vapor = smoothstep(-0.035,0.055,ring-margin);
    return vec4(max(margin,ring),n,crown,vapor);
}

vec3 incandescent(float heat) {
    vec3 col = mix(vec3(0.105,0.032,0.021),vec3(0.83,0.105,0.008),smoothstep(0.02,0.40,heat));
    col = mix(col,vec3(1.12,0.51,0.055),smoothstep(0.33,0.68,heat));
    return mix(col,vec3(1.24,1.14,0.87),smoothstep(0.58,1.02,heat));
}

vec3 shade(vec3 p, vec4 f) {
    float y = (p.y-height)/width;
    // A short shadow sample resolves the edges of the billows. The longer
    // one keeps the underside in shadow as the last orange seams cool.
    float nearSun = field(p + sun*width*0.042,false).x;
    float farSun = field(p + sun*width*0.32,false).x;
    float relief = clamp(0.45+(f.x-nearSun)*7.7,0.0,1.0);
    float sky = 1.0-smoothstep(-0.11,0.18,farSun);
    float high = smoothstep(-0.36,0.45,y);
    float under = f.z*(1.0-smoothstep(-0.38,0.04,y));
    float light = (0.19+0.81*Daylight)*(0.075+0.47*relief+0.28*sky+0.18*high);
    light *= 1.0-0.36*under;
    vec3 ash = mix(vec3(0.055,0.047,0.055),vec3(0.88,0.835,0.75),light*light);
    float dirt = 1.0-smoothstep(0.1,0.60,p.y/width);
    ash += dirt*vec3(0.065,0.043,0.025)*(0.4+Daylight);
    // Warm light leaks onto the column while the folds are still incandescent.
    float spill = spillStrength*exp(-1.35*abs(y+0.28));
    ash += vec3(0.26,0.078,0.016)*spill*(1.0-0.48*sky);
    float reflected = lift*(1.0-boil)*exp(-3.8*abs(y+0.85));
    ash += vec3(0.72,0.27,0.045)*reflected*(0.55+0.45*relief);
    // The growing globe has a pale center and a cooler, textured limb.
    // As the crown opens, the remaining light retreats into the creases.
    vec3 radial = p-vec3(0.0,height,0.0);
    float facing = clamp(dot(radial,Eye-p)/max(length(radial)*length(Eye-p),0.0001),0.0,1.0);
    float globe = 0.48 + 0.50*facing + 0.34*flash - 0.10*y - 0.38*f.y;
    float seams = 0.79 - 0.34*y - 0.72*f.y + 0.34*(1.0-relief) - 0.34*sky;
    seams -= 0.20*under;
    float hot = mix(0.11-0.18*f.y,mix(globe,seams,boil),f.z) - cooling;
    vec3 smoke = mix(ash,incandescent(hot),smoothstep(0.10,0.38,hot));
    return mix(smoke,vec3(0.87,0.86,0.81)*(0.35+0.65*Daylight),f.w);
}

// A high-pass pattern from the stationary lattice breaks up sample bands
// without coherent diagonal lines or frame-to-frame sparkle.
float jitterAt(ivec2 pixel) {
    float center = texelFetch(Noise,pixel & 255,0).r;
    float neighbors = texelFetch(Noise,(pixel+ivec2(1,0)) & 255,0).r
                    + texelFetch(Noise,(pixel-ivec2(1,0)) & 255,0).r
                    + texelFetch(Noise,(pixel+ivec2(0,1)) & 255,0).r
                    + texelFetch(Noise,(pixel-ivec2(0,1)) & 255,0).r;
    return clamp(0.5+0.81*(center-0.25*neighbors),0.0,1.0);
}

void main() {
    width = Shape.x;
    height = Shape.y;
    drift = Shape.z;
    flash = 1.0-smoothstep(4.0,26.0,Age);
    boil = smoothstep(13.0,56.0,Age);
    spread = smoothstep(28.0,88.0,Age);
    lift = smoothstep(2.0,17.0,Age);
    skirtRadius = mix(0.45,0.92,smoothstep(20.0,170.0,Age));
    rollAmount = 0.72*spread+0.45*(1.0-exp(-Age/210.0));
    skirtLoss = 0.72*(1.0-lift)+0.42*smoothstep(160.0,405.0,Age);
    spillStrength = lift*(1.0-smoothstep(56.0,155.0,Age));
    breakup = smoothstep(235.0,640.0,Age);
    cooling = 1.22*smoothstep(35.0,215.0,Age);
    collar = smoothstep(38.0,68.0,Age)*(1.0-smoothstep(90.0,150.0,Age));
    fade = 1.0-smoothstep(402.0,640.0,Age);

    vec3 ray = normalize(Ray);
    vec3 safeRay = mix(vec3(1.e-7),ray,greaterThan(abs(ray),vec3(1.e-7)));
    vec3 a = (BoundsMin-Eye)/safeRay, b = (BoundsMax-Eye)/safeRay;
    vec3 lo = min(a,b), hi = max(a,b);
    float start = max(0.0,max(max(lo.x,lo.y),lo.z));
    float end = min(min(hi.x,hi.y),hi.z);

    // Clip each ray at the first opaque surface using the same view and
    // projection as the world, including camera roll, bobbing and zoom.
    float depth = texture(SceneDepth,gl_FragCoord.xy/Viewport).r;
    if (depth < 1.0) {
        float z = depth*2.0-1.0;
        vec4 o = ProjMat*ModelViewMat*vec4(0,0,0,1);
        vec4 v = ProjMat*ModelViewMat*vec4(ray*Scale,0);
        end = min(end,(o.z-z*o.w)/(z*v.w-v.z));
    }
    if (end <= start) discard;

    // Small, stationary sub-step offsets hide slices without flickering as
    // the simulation advances. Skip empty space and stop behind dense smoke.
    float dt = width*(Steps >= 60 ? 2.60 : 2.33)/float(Steps);
    float jitter = mix(0.5,jitterAt(ivec2(gl_FragCoord.xy)),0.45);
    float edge = 0.042+0.64*dt/width;
    float t = start + dt*jitter;
    vec4 sum = vec4(0);
    for (int i=0;i<192;i++) {
        if (t>=end || sum.a>0.992) break;
        vec3 p = Eye+ray*t;
        vec4 f = field(p,true);
        if (f.x < -0.11) {
            t += max(dt,(-f.x-0.09)*width*0.24);
            continue;
        }
        float density = smoothstep(-edge,edge,f.x)*fade*mix(1.0,0.12*collar,f.w);
        float skirt = (1.0-f.z)*smoothstep(0.19,0.84,length(p.xz)/width);
        density *= mix(1.0,0.22,skirt);
        if (density < 0.0001) { t += dt; continue; }
        float alpha = 1.0-exp(-density*17.0*min(dt,end-t)/width);
        sum += (1.0-sum.a)*vec4(shade(p,f)*alpha,alpha);
        t += dt;
    }
    if (sum.a<0.002) discard;
    fragColor = vec4(sum.rgb/sum.a,sum.a);
}
