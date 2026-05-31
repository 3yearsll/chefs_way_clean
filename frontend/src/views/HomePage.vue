<template>
  <div class="home-page">
    <!-- 导航栏 - 滚动时变化 -->
    <nav ref="navbar" class="fixed w-full bg-transparent transition-all duration-300 z-50">
      <div class="container mx-auto px-4 py-4 flex justify-between items-center">
        <div class="flex items-center">
          <div class="text-primary text-2xl mr-2">
            <i class="fa fa-fire"></i>
          </div>
          <div>
            <h1 class="text-lg font-bold text-dark transition-colors duration-300">知食煮义</h1>
          </div>
        </div>
        <div class="hidden md:flex space-x-8">
          <a href="#features" class="text-dark hover:text-primary transition-colors duration-300">功能</a>
          <a href="#audience" class="text-dark hover:text-primary transition-colors duration-300">适用人群</a>
          <a href="#testimonials" class="text-dark hover:text-primary transition-colors duration-300">用户评价</a>
        </div>
        <button class="md:hidden text-primary text-xl" @click="toggleMobileMenu">
          <i class="fa fa-bars"></i>
        </button>
      </div>
    </nav>

    <!-- 英雄区域 -->
    <section ref="heroSection" class="container mx-auto px-4 pt-32 pb-20 md:pt-40 md:pb-32 flex flex-col items-center text-center opacity-0 relative z-10">
      <!-- 装饰背景元素 -->
      <div class="absolute top-20 left-10 w-64 h-64 bg-orange-200 rounded-full mix-blend-multiply filter blur-3xl opacity-30 animate-blob"></div>
      <div class="absolute top-20 right-10 w-64 h-64 bg-yellow-200 rounded-full mix-blend-multiply filter blur-3xl opacity-30 animate-blob animation-delay-2000"></div>
      <div class="absolute bottom-20 left-1/2 w-64 h-64 bg-pink-200 rounded-full mix-blend-multiply filter blur-3xl opacity-30 animate-blob animation-delay-4000"></div>

      <div class="max-w-5xl relative z-10">
        <!-- 主标题 -->
        <h1 class="text-5xl md:text-6xl lg:text-7xl font-extrabold mb-8 leading-tight slide-up tracking-tight text-gray-900" style="animation-delay: 100ms">
          用 <span class="text-primary">AI</span> 和 <span class="text-primary">流程图</span>，<br>
          解锁你的烹饪进化论
        </h1>
        
        <!-- 副标题 -->
        <p class="text-xl md:text-2xl text-gray-600 mb-12 slide-up max-w-3xl mx-auto leading-relaxed" style="animation-delay: 300ms">
          将模糊的经验转化为清晰的路径。让 AI 助手成为你的厨房军师，<br class="hidden md:block">将手忙脚乱的烹饪，变为一场高效率的艺术表演。
        </p>
        
        <!-- 主CTA按钮 -->
        <button 
          class="group bg-gradient-to-r from-orange-500 to-orange-600 hover:from-orange-600 hover:to-orange-700 text-white font-bold py-4 px-10 rounded-full shadow-xl hover:shadow-2xl transition-all duration-300 text-lg flex items-center justify-center mx-auto transform hover:-translate-y-1 active:translate-y-0 slide-up" 
          style="animation-delay: 500ms"
          @click="handleGetStarted"
        >
          <span>免费开启我的美味进化之旅</span>
          <i class="fa fa-arrow-right ml-3 transition-transform group-hover:translate-x-1"></i>
        </button>
      </div>
      
      <!-- 主视觉图片 -->
      <div class="mt-16 w-full max-w-5xl rounded-3xl overflow-hidden shadow-2xl slide-up border-4 border-white/50" style="animation-delay: 700ms; transform: perspective(1000px) rotateX(2deg);">
        <img src="https://picsum.photos/id/292/1200/600" alt="精美烹饪流程图与AI助手界面展示" class="w-full h-auto transform hover:scale-105 transition-transform duration-700">
      </div>
    </section>

    <!-- 核心特性区 -->
    <section class="container mx-auto px-4 py-24" id="features">
      <h2 ref="featuresTitle" class="text-4xl font-bold mb-20 text-center opacity-0 text-gray-800">核心特性</h2>
      
      <div class="grid grid-cols-1 md:grid-cols-3 gap-10">
        <!-- 功能卡片1 -->
        <div ref="featureCard1" class="group bg-white rounded-2xl p-8 shadow-lg hover:shadow-2xl transition-all duration-500 opacity-0 border border-gray-100" data-delay="100">
          <div class="w-16 h-16 bg-orange-50 rounded-2xl flex items-center justify-center mb-8 transform transition-all duration-500 group-hover:scale-110 group-hover:rotate-3 group-hover:bg-orange-100">
            <i class="fa fa-sitemap text-primary text-3xl"></i>
          </div>
          <h3 class="text-2xl font-bold mb-4 text-gray-800 group-hover:text-primary transition-colors">告别模糊，拥抱逻辑之美</h3>
          <p class="text-gray-600 leading-relaxed">
            还在为菜谱里"少许"、"适量"的模糊描述而头疼吗？在"知食煮义"，你将使用创新的流程图来构建食谱。备菜、烹饪、调味，每一个步骤、每一个分支判断都清晰直观。
          </p>
        </div>
        
        <!-- 功能卡片2 -->
        <div ref="featureCard2" class="group bg-white rounded-2xl p-8 shadow-lg hover:shadow-2xl transition-all duration-500 opacity-0 border border-gray-100" data-delay="200">
          <div class="w-16 h-16 bg-blue-50 rounded-2xl flex items-center justify-center mb-8 transform transition-all duration-500 group-hover:scale-110 group-hover:rotate-3 group-hover:bg-blue-100">
            <i class="fa fa-line-chart text-blue-500 text-3xl"></i>
          </div>
          <h3 class="text-2xl font-bold mb-4 text-gray-800 group-hover:text-blue-500 transition-colors">你的烹饪日记，也是你的成长阶梯</h3>
          <p class="text-gray-600 leading-relaxed">
            烹饪的成长源于对经验的总结。"知食煮义"为你提供了完美的复盘工具。今天盐放多了？下次减少2克；这次的火候恰到好处？记录下温度和时间。
          </p>
        </div>
        
        <!-- 功能卡片3 -->
        <div ref="featureCard3" class="group bg-white rounded-2xl p-8 shadow-lg hover:shadow-2xl transition-all duration-500 opacity-0 border border-gray-100" data-delay="300">
          <div class="w-16 h-16 bg-purple-50 rounded-2xl flex items-center justify-center mb-8 transform transition-all duration-500 group-hover:scale-110 group-hover:rotate-3 group-hover:bg-purple-100">
            <i class="fa fa-robot text-purple-500 text-3xl"></i>
          </div>
          <h3 class="text-2xl font-bold mb-4 text-gray-800 group-hover:text-purple-500 transition-colors">厨房里的"最强大脑"</h3>
          <p class="text-gray-600 leading-relaxed">
            当你的个人知识库日渐丰富，"知食煮义"的AI助手便会成为你的得力拍档。想规划一周晚餐？一键生成营养均衡的菜单。朋友聚会要做一桌大餐？AI能瞬间分析所有菜品。
          </p>
        </div>
      </div>
    </section>

    <!-- 功能展示轮播 -->
    <section ref="featureShowcase" class="container mx-auto px-4 py-16 bg-white rounded-3xl shadow-md my-8 opacity-0">
      <h2 class="text-3xl font-bold mb-12 text-center">功能展示</h2>
      
      <div class="swiper feature-swiper">
        <div class="swiper-wrapper">
          <!-- 展示1 -->
          <div class="swiper-slide">
            <div class="flex flex-col md:flex-row items-center p-4">
              <div class="w-full md:w-1/2 mb-6 md:mb-0 md:pr-8">
                <h3 class="text-xl font-semibold mb-4">流程图式食谱创作</h3>
                <p class="text-gray-600 mb-4">直观的拖拽界面，让你轻松创建包含分支判断的动态食谱，告别传统菜谱的模糊描述。</p>
                <ul class="text-gray-600 space-y-2">
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>精确记录每种食材用量</span>
                  </li>
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>添加分支条件判断</span>
                  </li>
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>步骤节点添加图片和笔记</span>
                  </li>
                </ul>
              </div>
              <div class="w-full md:w-1/2">
                <img src="https://picsum.photos/id/488/600/400" alt="流程图式食谱创作界面" class="w-full h-auto rounded-xl shadow-lg">
              </div>
            </div>
          </div>
          
          <!-- 展示2 -->
          <div class="swiper-slide">
            <div class="flex flex-col md:flex-row items-center p-4">
              <div class="w-full md:w-1/2 mb-6 md:mb-0 md:pr-8">
                <h3 class="text-xl font-semibold mb-4">烹饪成长记录与分析</h3>
                <p class="text-gray-600 mb-4">记录每一次烹饪的细节和结果，系统自动分析你的进步轨迹，找出可以优化的空间。</p>
                <ul class="text-gray-600 space-y-2">
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>版本化管理你的食谱迭代</span>
                  </li>
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>自动生成烹饪数据分析</span>
                  </li>
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>智能推荐改进方向</span>
                  </li>
                </ul>
              </div>
              <div class="w-full md:w-1/2">
                <img src="https://picsum.photos/id/493/600/400" alt="烹饪成长记录与分析界面" class="w-full h-auto rounded-xl shadow-lg">
              </div>
            </div>
          </div>
          
          <!-- 展示3 -->
          <div class="swiper-slide">
            <div class="flex flex-col md:flex-row items-center p-4">
              <div class="w-full md:w-1/2 mb-6 md:mb-0 md:pr-8">
                <h3 class="text-xl font-semibold mb-4">AI智能烹饪助手</h3>
                <p class="text-gray-600 mb-4">你的私人厨房军师，为你规划菜单、优化流程，让复杂烹饪变得轻松简单。</p>
                <ul class="text-gray-600 space-y-2">
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>智能菜单规划与食材采购</span>
                  </li>
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>多任务烹饪流程优化</span>
                  </li>
                  <li class="flex items-start">
                    <i class="fa fa-check-circle text-primary mt-1 mr-2"></i>
                    <span>实时烹饪问题解答</span>
                  </li>
                </ul>
              </div>
              <div class="w-full md:w-1/2">
                <img src="https://picsum.photos/id/225/600/400" alt="AI智能烹饪助手界面" class="w-full h-auto rounded-xl shadow-lg">
              </div>
            </div>
          </div>
        </div>
        <!-- 轮播控制 -->
        <div class="swiper-button-prev text-primary"></div>
        <div class="swiper-button-next text-primary"></div>
        <div class="swiper-pagination mt-8"></div>
      </div>
    </section>

    <!-- 目标用户区 -->
    <section class="container mx-auto px-4 py-16" id="audience">
      <h2 ref="audienceTitle" class="text-3xl font-bold mb-12 text-center opacity-0">为谁设计</h2>
      
      <div class="grid grid-cols-1 md:grid-cols-2 gap-8">
        <!-- 目标用户1 -->
        <div ref="audienceCard1" class="bg-white rounded-xl p-8 shadow-md card-hover opacity-0" data-delay="100">
          <div class="w-16 h-16 bg-primary/10 rounded-full flex items-center justify-center mb-6">
            <i class="fa fa-graduation-cap text-primary text-2xl"></i>
          </div>
          <h3 class="text-xl font-semibold mb-4">如果你是烹饪新手…</h3>
          <p class="text-gray-600">
            "知食煮义"是你最耐心、最聪明的导师。它会帮你记录下每一次的勇敢尝试，将那些"感觉"和"凭经验"转化为精确的数据和流程，让你的厨艺成长之路清晰而坚定。
          </p>
        </div>
        
        <!-- 目标用户2 -->
        <div ref="audienceCard2" class="bg-white rounded-xl p-8 shadow-md card-hover opacity-0" data-delay="200">
          <div class="w-16 h-16 bg-primary/10 rounded-full flex items-center justify-center mb-6">
            <i class="fa fa-star text-primary text-2xl"></i>
          </div>
          <h3 class="text-xl font-semibold mb-4">如果你是美食爱好者/烹饪高手…</h3>
          <p class="text-gray-600">
            "知食煮义"是你的个人知识库与创作伙伴。系统化管理你脑海中无数的灵感和私房菜谱，利用AI助手极大提升多任务烹饪效率，让你有更多精力投入到美食的创作与享受中。
          </p>
        </div>
      </div>
    </section>

    <!-- 用户评价区 -->
    <section ref="testimonialsSection" class="container mx-auto px-4 py-16 opacity-0" id="testimonials">
      <h2 class="text-3xl font-bold mb-12 text-center">用户评价</h2>
      
      <div class="swiper testimonial-swiper">
        <div class="swiper-wrapper">
          <!-- 评价1 -->
          <div class="swiper-slide px-4">
            <div class="bg-white p-6 rounded-xl shadow-md h-full">
              <div class="flex items-center mb-4">
                <img src="https://picsum.photos/id/64/100/100" alt="用户头像" class="w-12 h-12 rounded-full object-cover mr-4">
                <div>
                  <h4 class="font-medium">陈小姐</h4>
                  <div class="text-primary text-sm">
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                  </div>
                </div>
              </div>
              <p class="text-gray-600 italic">"作为一个厨房小白，知食煮义彻底改变了我对烹饪的看法。流程图式的菜谱让我不再迷茫，每次做菜都像在解一道有趣的谜题。三个月下来，我已经能做出一桌像样的家常菜了！"</p>
            </div>
          </div>
          
          <!-- 评价2 -->
          <div class="swiper-slide px-4">
            <div class="bg-white p-6 rounded-xl shadow-md h-full">
              <div class="flex items-center mb-4">
                <img src="https://picsum.photos/id/91/100/100" alt="用户头像" class="w-12 h-12 rounded-full object-cover mr-4">
                <div>
                  <h4 class="font-medium">王先生</h4>
                  <div class="text-primary text-sm">
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star-half-o"></i>
                  </div>
                </div>
              </div>
              <p class="text-gray-600 italic">"喜欢研究新菜式，但总是记不住每次的调整。知食煮义的版本管理功能太实用了，现在我的每道菜都在不断进化，家人都说我的厨艺进步神速！"</p>
            </div>
          </div>
          
          <!-- 评价3 -->
          <div class="swiper-slide px-4">
            <div class="bg-white p-6 rounded-xl shadow-md h-full">
              <div class="flex items-center mb-4">
                <img src="https://picsum.photos/id/26/100/100" alt="用户头像" class="w-12 h-12 rounded-full object-cover mr-4">
                <div>
                  <h4 class="font-medium">李女士</h4>
                  <div class="text-primary text-sm">
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                  </div>
                </div>
              </div>
              <p class="text-gray-600 italic">"周末经常招待朋友，AI助手帮我规划菜单和烹饪流程太给力了！以前做一桌菜忙得团团转，现在按照AI的统筹安排，轻松多了，还能腾出时间陪客人聊天。"</p>
            </div>
          </div>
          
          <!-- 评价4 -->
          <div class="swiper-slide px-4">
            <div class="bg-white p-6 rounded-xl shadow-md h-full">
              <div class="flex items-center mb-4">
                <img src="https://picsum.photos/id/65/100/100" alt="用户头像" class="w-12 h-12 rounded-full object-cover mr-4">
                <div>
                  <h4 class="font-medium">张师傅</h4>
                  <div class="text-primary text-sm">
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star"></i>
                    <i class="fa fa-star-o"></i>
                  </div>
                </div>
              </div>
              <p class="text-gray-600 italic">"作为一名私房菜厨师，知食煮义帮我系统化管理了我的独家菜谱。流程图能清晰展示每道菜的关键控制点，现在带徒弟也方便多了。"</p>
            </div>
          </div>
        </div>
        <!-- 轮播控制 -->
        <div class="swiper-pagination mt-8"></div>
      </div>
    </section>

    <!-- CTA区域 -->
    <section ref="ctaSection" class="container mx-auto px-4 py-20 bg-primary/10 rounded-3xl my-16 text-center opacity-0">
      <h2 class="text-3xl font-bold mb-6">准备好开始你的烹饪进化之旅了吗？</h2>
      <p class="text-lg text-gray-600 mb-10 max-w-2xl mx-auto">
        加入知食煮义，告别盲目模仿，开始创作属于自己的传家美味，让每一次烹饪都成为一次进步。
      </p>
      <div class="flex flex-col sm:flex-row justify-center gap-4">
        <button 
          class="bg-primary hover:bg-primary/90 text-white font-medium py-3 px-8 rounded-full shadow-lg transition-all duration-300 text-lg flex items-center justify-center transform hover:scale-105"
          @click="handleGetStarted"
        >
          <span>免费开启我的美味进化之旅</span>
          <i class="fa fa-arrow-right ml-2"></i>
        </button>
        <button class="bg-white hover:bg-gray-50 text-dark font-medium py-3 px-8 rounded-full shadow-lg transition-all duration-300 text-lg flex items-center justify-center border border-gray-200 transform hover:scale-105">
          <i class="fa fa-play-circle mr-2"></i>
          <span>观看演示视频</span>
        </button>
      </div>
    </section>

    <!-- 页脚 -->
    <footer class="bg-dark text-white py-12">
      <div class="container mx-auto px-4">
        <div class="flex flex-col md:flex-row justify-between items-center mb-8">
          <div class="flex items-center mb-6 md:mb-0">
            <div class="text-primary text-3xl mr-2">
              <i class="fa fa-fire"></i>
            </div>
            <div>
              <h1 class="text-xl font-bold text-white">知食煮义</h1>
              <p class="text-sm text-gray-400">解锁你的烹饪进化论</p>
            </div>
          </div>
          <div class="flex space-x-6">
            <a href="#" class="text-gray-400 hover:text-primary transition-colors duration-300">
              <i class="fa fa-weixin text-xl"></i>
            </a>
            <a href="#" class="text-gray-400 hover:text-primary transition-colors duration-300">
              <i class="fa fa-weibo text-xl"></i>
            </a>
            <a href="#" class="text-gray-400 hover:text-primary transition-colors duration-300">
              <i class="fa fa-instagram text-xl"></i>
            </a>
            <a href="#" class="text-gray-400 hover:text-primary transition-colors duration-300">
              <i class="fa fa-youtube-play text-xl"></i>
            </a>
          </div>
        </div>
        <div class="grid grid-cols-1 md:grid-cols-4 gap-8 mb-8">
          <div>
            <h3 class="text-white font-medium mb-4">产品</h3>
            <ul class="space-y-2 text-sm text-gray-400">
              <li><a href="#" class="hover:text-primary transition-colors duration-300">功能介绍</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">使用教程</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">价格方案</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">更新日志</a></li>
            </ul>
          </div>
          <div>
            <h3 class="text-white font-medium mb-4">资源</h3>
            <ul class="space-y-2 text-sm text-gray-400">
              <li><a href="#" class="hover:text-primary transition-colors duration-300">博客</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">社区</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">帮助中心</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">常见问题</a></li>
            </ul>
          </div>
          <div>
            <h3 class="text-white font-medium mb-4">公司</h3>
            <ul class="space-y-2 text-sm text-gray-400">
              <li><a href="#" class="hover:text-primary transition-colors duration-300">关于我们</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">联系我们</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">招贤纳士</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">媒体报道</a></li>
            </ul>
          </div>
          <div>
            <h3 class="text-white font-medium mb-4">法律</h3>
            <ul class="space-y-2 text-sm text-gray-400">
              <li><a href="#" class="hover:text-primary transition-colors duration-300">隐私政策</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">服务条款</a></li>
              <li><a href="#" class="hover:text-primary transition-colors duration-300">Cookie政策</a></li>
            </ul>
          </div>
        </div>
        <div class="border-t border-white/10 pt-8 text-center text-sm text-gray-400">
          <p>© 2023 知食煮义 - 解锁你的烹饪进化论</p>
          <p class="mt-2">让每一次烹饪都成为一次进步</p>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/userLoginStore'
import ACCESS_ENUM from '@/access/accessEnum'

/**
 * 首页组件 - 知食煮义介绍页面
 * 精美的营销落地页，展示产品特性和价值主张
 */

const router = useRouter()
const userStore = useLoginUserStore()

// 模板引用
const navbar = ref()
const heroSection = ref()
const featuresTitle = ref()
const featureCard1 = ref()
const featureCard2 = ref()
const featureCard3 = ref()
const featureShowcase = ref()
const audienceTitle = ref()
const audienceCard1 = ref()
const audienceCard2 = ref()
const testimonialsSection = ref()
const ctaSection = ref()

// 移动端菜单状态
const mobileMenuOpen = ref(false)

// Swiper 实例
let featureSwiper: any = null
let testimonialSwiper: any = null

// 切换移动端菜单
const toggleMobileMenu = () => {
  mobileMenuOpen.value = !mobileMenuOpen.value
}

// 处理"开始使用"按钮点击
const handleGetStarted = () => {
  const loginUser = userStore.loginUser
  const isLoggedIn = loginUser && loginUser.userRole && loginUser.userRole !== ACCESS_ENUM.NOT_LOGIN
  
  if (isLoggedIn) {
    // 已登录用户跳转到仪表板
    router.push('/recipegallery')
  } else {
    // 未登录用户跳转到登录页面
    router.push('/user/login')
  }
}

// 平滑滚动到指定元素
const smoothScrollTo = (elementId: string) => {
  const element = document.getElementById(elementId)
  if (element) {
    element.scrollIntoView({ behavior: 'smooth' })
  }
}

// 初始化滚动动画观察器
const initScrollAnimations = () => {
  const observerOptions = {
    root: null,
    rootMargin: '0px',
    threshold: 0.1
  }
  
  const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        const element = entry.target as HTMLElement
        
        if (element.hasAttribute('data-delay')) {
          const delay = parseInt(element.getAttribute('data-delay') || '0')
          setTimeout(() => {
            element.classList.add('scale-in')
          }, delay)
        } else if (element.id?.includes('title')) {
          element.classList.add('slide-up')
        } else {
          element.classList.add('fade-in')
        }
        
        observer.unobserve(element)
      }
    })
  }, observerOptions)
  
  // 观察需要动画的元素
  const elementsToObserve = [
    heroSection.value,
    featuresTitle.value,
    featureCard1.value,
    featureCard2.value,
    featureCard3.value,
    featureShowcase.value,
    audienceTitle.value,
    audienceCard1.value,
    audienceCard2.value,
    testimonialsSection.value,
    ctaSection.value
  ].filter(Boolean)
  
  elementsToObserve.forEach(el => observer.observe(el))
}

// 初始化导航栏滚动效果
const initNavbarScroll = () => {
  const handleScroll = () => {
    if (window.scrollY > 50) {
      navbar.value?.classList.add('nav-scrolled')
      navbar.value?.classList.remove('bg-transparent')
    } else {
      navbar.value?.classList.remove('nav-scrolled')
      navbar.value?.classList.add('bg-transparent')
    }
  }
  
  window.addEventListener('scroll', handleScroll)
}

// 初始化 Swiper 轮播
const initSwipers = async () => {
  // 确保 Swiper 库已加载
  await nextTick()
  
  try {
    // 使用全局 Swiper 对象（从 CDN 加载）
    if (typeof window !== 'undefined' && (window as any).Swiper) {
      const Swiper = (window as any).Swiper
      
      // 功能展示轮播
      featureSwiper = new Swiper('.feature-swiper', {
        loop: true,
        autoplay: { delay: 6000 },
        navigation: {
          nextEl: '.swiper-button-next',
          prevEl: '.swiper-button-prev',
        },
        pagination: {
          el: '.swiper-pagination',
          clickable: true,
        }
      })
      
      // 评价轮播
      testimonialSwiper = new Swiper('.testimonial-swiper', {
        loop: true,
        autoplay: { delay: 5000 },
        pagination: {
          el: '.swiper-pagination',
          clickable: true,
        },
        breakpoints: {
          640: { slidesPerView: 1 },
          768: { slidesPerView: 2 },
          1024: { slidesPerView: 3 },
        }
      })
    } else {
      console.warn('Swiper 库未加载，轮播功能将不可用')
    }
  } catch (error) {
    console.error('初始化 Swiper 失败:', error)
  }
}

// 组件挂载后初始化
onMounted(async () => {
  try {
    // 初始化各种功能
    initScrollAnimations()
    initNavbarScroll()
    
    // 延迟初始化 Swiper，确保 DOM 完全渲染
    setTimeout(() => {
      initSwipers().catch(console.error)
    }, 100)
    
    // 添加平滑滚动事件监听
    document.querySelectorAll('a[href^="#"]').forEach(anchor => {
      anchor.addEventListener('click', function (e) {
        e.preventDefault()
        const href = this.getAttribute('href')
        if (href) {
          smoothScrollTo(href.substring(1))
        }
      })
    })
  } catch (error) {
    console.error('页面初始化失败:', error)
  }
})
</script>

<style lang="less" scoped>
.home-page {
  overflow-x: hidden;
  font-family: 'PingFang SC', 'Helvetica Neue', 'Arial', sans-serif;
  background-color: #fff9f0;
  min-height: 100vh;
  
  // Tailwind 自定义颜色变量
  --color-primary: #ff7a00;
  --color-secondary: #3498DB;
  --color-neutral: #fff9f0;
  --color-dark: #2C3E50;
}

// 动画类
.fade-in {
  animation: fadeIn 0.8s ease forwards;
  opacity: 1 !important;
}

.slide-up {
  animation: slideUp 0.8s ease forwards;
  transform: translateY(0) !important;
  opacity: 1 !important;
}

.scale-in {
  animation: scaleIn 0.6s ease forwards;
  transform: scale(1) !important;
  opacity: 1 !important;
}

.card-hover {
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  
  &:hover {
    transform: translateY(-5px);
    box-shadow: 0 10px 25px -5px rgba(0, 0, 0, 0.1);
  }
}

// 动画关键帧
@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes slideUp {
  from { 
    transform: translateY(30px);
    opacity: 0;
  }
  to { 
    transform: translateY(0);
    opacity: 1;
  }
}

@keyframes scaleIn {
  from { 
    transform: scale(0.95);
    opacity: 0;
  }
  to { 
    transform: scale(1);
    opacity: 1;
  }
}

// 自定义样式来覆盖 Tailwind
:deep(.bg-primary) {
  background-color: var(--color-primary) !important;
}

:deep(.text-primary) {
  color: var(--color-primary) !important;
}

:deep(.bg-dark) {
  background-color: var(--color-dark) !important;
}

:deep(.text-dark) {
  color: var(--color-dark) !important;
}

:deep(.bg-neutral) {
  background-color: var(--color-neutral) !important;
}

// Swiper 样式覆盖
:deep(.swiper-button-next),
:deep(.swiper-button-prev) {
  color: var(--color-primary) !important;
}

:deep(.swiper-pagination-bullet-active) {
  background-color: var(--color-primary) !important;
}

.nav-scrolled {
  background-color: rgba(255, 255, 255, 0.8) !important;
  backdrop-filter: blur(12px);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);
}

@keyframes blob {
  0% { transform: translate(0px, 0px) scale(1); }
  33% { transform: translate(30px, -50px) scale(1.1); }
  66% { transform: translate(-20px, 20px) scale(0.9); }
  100% { transform: translate(0px, 0px) scale(1); }
}

.animate-blob {
  animation: blob 7s infinite;
}

.animation-delay-2000 {
  animation-delay: 2s;
}

.animation-delay-4000 {
  animation-delay: 4s;
}
</style>