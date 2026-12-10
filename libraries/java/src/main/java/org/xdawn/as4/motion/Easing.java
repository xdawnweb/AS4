package org.xdawn.as4.motion;

public enum Easing {
    LINEAR {
        @Override
        public double apply(double progress) {
            return progress;
        }
    },
    EASE_IN_CUBIC {
        @Override
        public double apply(double progress) {
            return progress * progress * progress;
        }
    },
    EASE_OUT_CUBIC {
        @Override
        public double apply(double progress) {
            double inverse = 1 - progress;
            return 1 - inverse * inverse * inverse;
        }
    },
    EASE_IN_OUT_CUBIC {
        @Override
        public double apply(double progress) {
            return progress < 0.5
                    ? 4 * progress * progress * progress
                    : 1 - Math.pow(-2 * progress + 2, 3) / 2;
        }
    };

    public abstract double apply(double progress);
}
