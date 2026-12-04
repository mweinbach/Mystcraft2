#version 150

// All positions are relative to the camera. The world is complete, but the
// hand, menus, subtitles and HUD have not been drawn and stay undistorted.
uniform sampler2D Scene;
uniform sampler2D Depth;
uniform mat4 InverseClip;
uniform mat4 Clip;
uniform vec2 Viewport;
uniform float Intensity;
uniform float Daylight;
uniform vec4 Lamp;       // luminous center and apparent source radius in blocks
uniform vec4 Response;   // immediate glare, warm light, adaptation, afterimage
uniform vec3 Imprint;    // remembered screen position and radius
uniform vec4 Wave;       // center and current radius
uniform vec4 Wake;       // time relative to arrival, rim, kick, dust
out vec4 fragColor;

vec3 positionAt(vec2 uv, float depth) {
    vec4 p = InverseClip * vec4(uv*2.0-1.0, depth*2.0-1.0, 1.0);
    return p.xyz / p.w;
}

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(.1031,.11369,.13787));
    q += dot(q, q.yzx+19.19);
    return fract((q.x+q.y)*q.z);
}

float mist(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f*f*(3.0-2.0*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),
               mix(hash(i+vec2(0,1)),hash(i+1.0),f.x),f.y);
}

// Choose the neighbor on the same surface at a depth discontinuity. This keeps
// bright seams off the silhouettes of nearby trees, walls and moving entities.
vec3 tangentAt(vec2 uv, vec3 p, vec2 delta) {
    vec2 a = uv-delta, b = uv+delta;
    vec3 left = p-positionAt(a,texture(Depth,a).r);
    vec3 right = positionAt(b,texture(Depth,b).r)-p;
    return dot(left,left)<dot(right,right) ? left : right;
}

// Short contact shadows from the visible depth buffer. Off-screen cover of
// the light source itself is sampled against the world on the client.
float contact(vec3 p, vec3 toLight) {
    float shade = 0.0;
    for (int i=1; i<=8; i++) {
        float t = float(i)/8.0;
        vec3 samplePos = p + toLight*t*t*min(0.65,28.0/max(length(toLight),1.0));
        vec4 projected = Clip*vec4(samplePos,1.0);
        if (projected.w<=0.0) break;
        vec2 uv = projected.xy/projected.w*.5+.5;
        if (any(lessThan(uv,vec2(0))) || any(greaterThan(uv,vec2(1)))) break;
        vec3 seen = positionAt(uv,texture(Depth,uv).r);
        float gap = length(samplePos)-length(seen);
        float bias = .09+.002*length(p);
        shade = max(shade,smoothstep(bias,bias+.45+t,gap)*(1.0-smoothstep(3.0,16.0,gap)));
    }
    return 1.0-.82*shade;
}

vec3 illuminate(vec2 uv, vec3 p, vec3 ray, float depth, vec3 color) {
    float flash = Response.x, fire = Response.y;
    float dist = max(length(Lamp.xyz),.001);
    float angle = length(ray-Lamp.xyz/dist);
    float radius = clamp(Lamp.w/dist,.024,1.0);
    float halo = exp(-angle*angle/(radius*radius*2.0+.008));
    float scatter = exp(-angle/(radius+.32));
    float facing = max(0.0,1.0-.5*angle*angle);
    float direct = pow(facing,3.0);
    float foreground = depth<1.0 ? 1.0-smoothstep(dist-Lamp.w,dist,length(p)) : 0.0;

    // A warm scattering halo spills well beyond the luminous volume. Let
    // daylight blue give way to amber around the source. Preserve the dark
    // smoke and saturated orange folds already drawn over the sky.
    float blueSky = smoothstep(.015,.18,color.b-color.r);
    float openAir = depth<1.0 ? 0.0 : max(blueSky, .18*(1.0-Daylight));
    float horizon = exp(-2.8*abs(ray.y));
    float haze = fire*(.17*direct+.85*scatter+.28*horizon*direct);
    vec3 skyLight = mix(vec3(.92,.51,.22),vec3(1.0,.79,.42),flash);
    color = mix(color,skyLight,openAir*(1.0-exp(-haze*1.7)));

    // Faces looking into the light catch a warm highlight. Faces turned away
    // stay silhouetted. Preserve the texture under the strongest illumination.
    if (depth<1.0 && (flash>0.0 || fire>0.0)) {
        vec3 dx = tangentAt(uv,p,vec2(1.0/Viewport.x,0));
        vec3 dy = tangentAt(uv,p,vec2(0,1.0/Viewport.y));
        vec3 n = cross(dx,dy);
        n /= max(length(n),1.e-8);
        vec3 toLight = Lamp.xyz-p;
        float facingLight = max(0.0,dot(n,toLight/max(length(toLight),.001)));
        float lit = facingLight>0.0 ? facingLight*contact(p+n*.08,toLight) : 0.0;
        float falloff = 1.0/(1.0+dot(toLight,toLight)/33000.0);
        vec3 bounce = (.025+color*.27)*vec3(1.0,.67,.39);
        vec3 beam = (vec3(.11)+color*.9)*falloff*(.06+.94*lit);
        vec3 warmth = vec3(1.0,.47,.12)*fire*1.3 + vec3(1.0,.79,.44)*flash*6.2;
        color *= vec3(1.0,1.0-.07*fire,1.0-.22*fire);
        color += (1.0-color)*(1.0-exp(-(beam+bounce*.22)*warmth));
    }

    // Broad veiling glare with a tighter hot center. A foreground silhouette
    // blocks the core but still picks up some light scattered across the view.
    float warmth = fire*(.36*halo+.23*scatter)*(1.0-.91*foreground);
    float glare = flash*(.07+.82*direct+1.12*scatter+2.65*halo*(1.0-foreground));
    float veil = flash*(.24*direct+.72*scatter+.62*halo)*(1.0-.64*foreground);
    color = mix(color,vec3(1.0,.81,.49),1.0-exp(-veil));
    vec3 radiance = warmth*vec3(1.0,.38,.085) + glare*vec3(1.0,.84,.57);
    color += (1.0-color)*(1.0-exp(-radiance));

    // The surroundings briefly look darker as the eye recovers. Keep the
    // bright core readable and let the cool imprint stay on the retina.
    float luminance = dot(color,vec3(.2126,.7152,.0722));
    color *= 1.0-Response.z*(.49-.35*smoothstep(.55,1.0,luminance));
    if (Response.w>0.0) {
        vec2 q = (uv-Imprint.xy)*vec2(Viewport.x/Viewport.y,1)/max(Imprint.z,.025);
        float r = length(q)+.16*(mist(q*3.0)-.5);
        float spot = 1.0-smoothstep(.28,1.32,r);
        float fringe = exp(-7.0*(r-.96)*(r-.96));
        color = mix(color,vec3(.14,.10,.25),Response.w*spot*.24);
        color += (1.0-color)*vec3(.07,.045,.11)*Response.w*fringe;
    }
    return color;
}

// Bend the scene in a thin band at the visible tangent of the moving shell.
// At the crossing, the whole view compresses once, then settles with the kick.
vec2 displacement(vec2 uv, vec3 ray, float surface) {
    vec2 radial = uv-.5;
    vec2 shift = vec2(0);
    if (Wake.y>0.0) {
        float along = dot(Wave.xyz,ray);
        float miss = length(Wave.xyz-ray*along)-Wave.w;
        float band = max(1.2,Wave.w*.026);
        float edge = miss/band;
        vec4 projected = Clip*vec4(Wave.xyz,1);
        if (along>0.0 && along<surface && projected.w>.01) {
            vec2 away = uv-(.5+.5*projected.xy/projected.w);
            shift += away/max(.08,length(away))*edge*exp(-edge*edge)*Wake.y*.022;
        }
    }
    if (Wake.z>0.0) {
        float t = Wake.x;
        shift += radial*Wake.z*(.048*cos(.76*t)+.009*sin(uv.y*19.0-t*1.7));
    }
    return shift;
}

void main() {
    vec2 uv = gl_FragCoord.xy/Viewport;
    vec3 ray = normalize(positionAt(uv,.99)-positionAt(uv,0.0));
    float depth = texture(Depth,uv).r;
    vec2 shift = displacement(uv,ray,depth<1.0 ? length(positionAt(uv,depth)) : 1.e6);
    uv = clamp(uv+Intensity*shift,.5/Viewport,1.0-.5/Viewport);
    vec4 original = texture(Scene,uv);
    vec3 color = original.rgb;
    if (any(greaterThan(Response,vec4(0)))) {
        depth = texture(Depth,uv).r;
        color = illuminate(uv,positionAt(uv,depth),ray,depth,color);
    }
    if (Wake.z>0.0 || Wake.w>0.0) {
        vec2 q = (uv-.5)*vec2(Viewport.x/Viewport.y,1);
        float fringe = smoothstep(.18,1.0,length(q));
        color *= 1.0-Wake.z*(.08+.32*fringe);
        vec2 wind = vec2(.43,-.13)*Wake.x;
        vec2 flow = q*(5.0/(1.0+.055*max(Wake.x,0.0))) + wind;
        float grit = .60*mist(flow)+.28*mist(flow*2.17-wind*.14)+.12*mist(flow*5.31);
        float density = Wake.w*(.16+.58*grit)*(.55+.45*(1.0-uv.y));
        color = mix(color,vec3(.71,.59,.46)*(.18+.82*Daylight),density);
    }
    fragColor = vec4(mix(original.rgb,clamp(color,0.0,1.0),Intensity),original.a);
}
