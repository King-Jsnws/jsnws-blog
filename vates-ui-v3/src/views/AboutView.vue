<template>
  <div>
    <!-- 两句诗 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>

    <div style="background: var(--ui-page-bg)" class="my-animation-slide-bottom">
      <div class="about-container">
        <!-- 左侧整列：复用首页侧栏（个人卡、音乐等）+ 分类与标签索引；日历在右栏 -->
        <aside class="about-aside">
          <!-- 访客与浏览量并回个人卡内部，由 SiteInfoCard 按传入的真实数据渲染 -->
          <MyAside hide-calendar
                   @selectSort="selectSort"
                   @selectArticle="selectArticle"></MyAside>
        </aside>

        <main class="about-main">
          <!-- 个人头图 -->
          <section class="about-card about-profile">
            <el-avatar class="profile-avatar" shape="circle" :src="ownerAvatar"
                       :src-set="$avatar.srcSet(ownerAvatar, 100)"></el-avatar>

            <div class="profile-body">
              <div class="profile-kicker">
                <span class="profile-kicker-dot" aria-hidden="true"></span>
                <span>PUBLIC PROFILE</span>
                <template v-if="siteHost">
                  <span class="profile-kicker-sep" aria-hidden="true">/</span>
                  <span class="profile-kicker-host">{{ siteHost }}</span>
                </template>
              </div>

              <h1 class="profile-name">{{ heroTitle }}</h1>
              <p v-if="profileHandleText" class="profile-subtitle">{{ profileHandleText }}</p>
              <p v-if="profileLeadText" class="profile-tagline">{{ profileLeadText }}</p>

              <div v-if="profileStatusText" class="profile-status">
                <span class="profile-status-dot" aria-hidden="true"></span>
                <span>{{ profileStatusText }}</span>
              </div>
            </div>

            <div class="profile-actions">
              <a v-if="githubUrl"
                 class="ui-btn ui-btn--primary profile-action"
                 :href="githubUrl"
                 target="_blank"
                 rel="noopener noreferrer">
                <svg viewBox="0 0 640 640" width="14" height="14" fill="currentColor" aria-hidden="true">
                  <path d="M12 .3a12 12 0 0 0-3.8 23.4c.6.1.8-.3.8-.6v-2.2c-3.3.7-4-1.6-4-1.6-.6-1.4-1.4-1.8-1.4-1.8-1.1-.8.1-.8.1-.8 1.2.1 1.8 1.2 1.8 1.2 1.1 1.9 2.9 1.4 3.6 1 .1-.8.4-1.4.8-1.7-2.7-.3-5.5-1.3-5.5-5.9 0-1.3.5-2.4 1.2-3.2-.1-.3-.5-1.5.1-3.2 0 0 1-.3 3.3 1.2a11.5 11.5 0 0 1 6 0c2.3-1.5 3.3-1.2 3.3-1.2.6 1.7.2 2.9.1 3.2.8.8 1.2 1.9 1.2 3.2 0 4.6-2.8 5.6-5.5 5.9.4.4.8 1.1.8 2.2v3.3c0 .3.2.7.8.6A12 12 0 0 0 12 .3"/>
                </svg>
                GitHub
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"
                     aria-hidden="true">
                  <path d="M7 17 17 7"/>
                  <path d="M9 7h8v8"/>
                </svg>
              </a>
              <button type="button" class="ui-btn profile-action" @click="$router.push('/message')">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor" aria-hidden="true">
                  <path d="m6 18l-2.3 2.3q-.475.475-1.088.213T2 19.575V4q0-.825.588-1.412T4 2h16q.825 0 1.413.588T22 4v12q0 .825-.587 1.413T20 18zm-.85-2H20V4H4v13.125zM4 16V4z"/>
                </svg>
                去留言
              </button>
            </div>
          </section>

          <!-- 站内导航条：支持同页锚点跳转 -->
          <nav class="about-nav" aria-label="关于页导航">
            <button v-for="item in navItems"
                    :key="item.key"
                    type="button"
                    class="about-tab"
                    :class="{ 'about-tab--active': isTabActive(item) }"
                    @click="goTab(item)">
              <svg v-if="item.icon === 'user'" viewBox="0 0 24 24" width="16" height="16"
                   fill="currentColor" aria-hidden="true">
                <path d="M12 12.4c2.2 0 4-1.8 4-4s-1.8-4-4-4-4 1.8-4 4 1.8 4 4 4Zm0 1.8c-2.7 0-8 1.35-8 4v1.6h16v-1.6c0-2.65-5.3-4-8-4Z"/>
              </svg>
              <svg v-else-if="item.icon === 'archive'" viewBox="0 0 24 24" width="16" height="16"
                   fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
                   stroke-linejoin="round" aria-hidden="true">
                <rect x="3.4" y="4.6" width="17.2" height="4.4" rx="1.2"/>
                <path d="M5.2 9v9.4a1 1 0 0 0 1 1h11.6a1 1 0 0 0 1-1V9"/>
                <path d="M10 12.6h4"/>
              </svg>
              <svg v-else-if="item.icon === 'moments'" viewBox="0 0 24 24" width="16" height="16"
                   fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
                   stroke-linejoin="round" aria-hidden="true">
                <circle cx="8.2" cy="15.8" r="1.5"/>
                <path d="M8.2 10.6a5.2 5.2 0 0 1 5.2 5.2"/>
                <path d="M8.2 5.6a10.2 10.2 0 0 1 10.2 10.2"/>
              </svg>
              <svg v-else-if="item.icon === 'clock'" viewBox="0 0 24 24" width="16" height="16"
                   fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
                   stroke-linejoin="round" aria-hidden="true">
                <path d="M3.6 12a8.4 8.4 0 1 0 2.5-6"/>
                <path d="M3.6 4.6v4h4"/>
                <path d="M12 8v4.2l2.8 1.7"/>
              </svg>
              <svg v-else-if="item.icon === 'log'" viewBox="0 0 24 24" width="16" height="16"
                   fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
                   stroke-linejoin="round" aria-hidden="true">
                <path d="M5.4 4.6h13.2v14.8H5.4z"/>
                <path d="M8.6 8.4h6.8M8.6 12h6.8M8.6 15.6h4.2"/>
              </svg>
              <svg v-else-if="item.icon === 'link'" viewBox="0 0 24 24" width="16" height="16"
                   fill="currentColor" aria-hidden="true">
                <path d="M16 11.2c1.6 0 2.9-1.3 2.9-2.9S17.6 5.4 16 5.4s-2.9 1.3-2.9 2.9 1.3 2.9 2.9 2.9Zm-8 0c1.6 0 2.9-1.3 2.9-2.9S9.6 5.4 8 5.4 5.1 6.7 5.1 8.3 6.4 11.2 8 11.2Zm0 1.7c-2.3 0-6.9 1.15-6.9 3.4v1.7h13.8v-1.7c0-2.25-4.6-3.4-6.9-3.4Zm8 0c-.3 0-.6 0-.95.05 1.15.8 1.95 1.9 1.95 3.35v1.7h5.9v-1.7c0-2.25-4.6-3.4-6.9-3.4Z"/>
              </svg>
              <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="none"
                   stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
                   stroke-linejoin="round" aria-hidden="true">
                <path d="M4 6.2h16v10.4H9.4L5.2 20v-3.4H4z"/>
                <path d="M8.4 10h7.2M8.4 13h4.6"/>
              </svg>
              <span class="about-tab-label">{{ item.label }}</span>
              <span v-if="item.key === 'friends' && friendCount"
                    class="about-tab-count">{{ friendCount }}</span>
            </button>
          </nav>

          <div class="about-columns">
            <!-- 主列：个人说明 + 作品 -->
            <div class="about-col about-col--main">
              <section id="about-me" class="profile-panel profile-readme card-base" aria-labelledby="readme-title">
                <header class="profile-panel__header">
                  <div class="profile-panel__title">
                    <svg width="1em" height="1em" viewBox="0 0 24 24" aria-hidden="true">
                      <path fill="currentColor" d="M13 17.05q1.1-.525 2.213-.788T17.5 16q.9 0 1.763.15T21 16.6V6.7q-.825-.35-1.713-.525T17.5 6q-1.175 0-2.325.3T13 7.2zm-1.662 2.338q-.313-.088-.588-.238-.975-.575-2.05-.862T6.5 18q-1.05 0-2.062.275T2.5 19.05q-.525.275-1.012-.025T1 18.15V6.1q0-.275.138-.525T1.55 5.2q1.175-.575 2.413-.888T6.5 4q1.45 0 2.838.375T12 5.5q1.275-.75 2.663-1.125T17.5 4q1.3 0 2.538.313t2.412.887q.275.125.413.375T23 6.1v12.05q0 .575-.487.875t-1.013.025q-.925-.5-1.937-.775T17.5 18q-1.125 0-2.2.288t-2.05.862q-.275.15-.587.238t-.663.087t-.663-.088M14 8.776q0-.225.163-.462T14.525 8q.725-.25 1.45-.375T17.5 7.5q.5 0 .988.063t.962.162q.225.05.388.25t.162.45q0 .425-.275.625t-.7.1q-.35-.075-.737-.112T17.5 9q-.65 0-1.275.125t-1.2.325q-.45.175-.737-.025T14 8.775m0 5.5q0-.225.163-.462t.362-.313q.725-.25 1.45-.375T17.5 13q.5 0 .988.063t.962.162q.225.05.388.25t.162.45q0 .425-.275.625t-.7.1q-.35-.075-.737-.112T17.5 14.5q-.65 0-1.275.113t-1.2.312q-.45.175-.737-.012T14 14.275m0-2.75q0-.225.163-.462t.362-.313q.725-.25 1.45-.375t1.525-.125q.5 0 .988.063t.962.162q.225.05.388.25t.162.45q0 .425-.275.625t-.7.1q-.35-.075-.737-.112t-.788-.038q-.65 0-1.275.125t-1.2.325q-.45.175-.737-.025t-.288-.65"/>
                    </svg>
                    <h2 id="readme-title">README.md</h2>
                  </div>
                  <span class="profile-panel__meta">{{ readmeMeta }}</span>
                </header>

                <div class="profile-readme__body">
                  <p v-if="readmeQuote" class="profile-readme__quote">“{{ readmeQuote }}”</p>
                  <div class="prose profile-markdown" v-html="readmeHtml"></div>
                </div>
              </section>

              <!-- 本人项目：来自公开配置 aboutProjects，空值不渲染 -->
              <section v-if="projectItems.length" class="about-card">
                <div class="projects-head">
                  <div>
                    <p class="projects-kicker">MY PROJECTS</p>
                    <h2 class="projects-title">本人项目</h2>
                  </div>
                  <span class="projects-note">持续迭代中</span>
                </div>

                <div class="project-grid">
                  <component v-for="(project, index) in projectItems"
                             :key="'project-' + index"
                             :is="project.url ? 'a' : 'div'"
                             class="project-card"
                             :class="'project-card--' + projectColors[index % projectColors.length]"
                             :href="project.url || undefined"
                             :target="project.url ? '_blank' : undefined"
                             rel="noopener noreferrer">
                    <span class="project-icon" aria-hidden="true">
                      <svg v-if="index % 2 === 0" viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
                        <path d="M19 8.3q-.125 0-.263-.075T18.55 8l-.8-1.75l-1.75-.8q-.15-.05-.225-.187T15.7 5q0-.125.075-.262T16 4.55l1.75-.8l.8-1.75q.05-.15.188-.225T19 1.7q.125 0 .263.075T19.45 2l.8 1.75l1.75.8q.15.05.225.188T22.3 5q0 .125-.075.263T22 5.45l-1.75.8l-.8 1.75q-.05.15-.188.225T19 8.3Zm0 14q-.125 0-.263-.075T18.55 22l-.8-1.75l-1.75-.8q-.15-.05-.225-.188T15.7 19q0-.125.075-.263T16 18.55l1.75-.8l.8-1.75q.05-.15.188-.225T19 15.7q.125 0 .263.075t.187.225l.8 1.75l1.75.8q.15.05.225.188T22.3 19q0 .125-.075.263T22 19.45l-1.75.8l-.8 1.75q-.05.15-.188.225T19 22.3ZM9 18.575q-.275 0-.525-.15T8.1 18l-1.6-3.5L3 12.9q-.275-.125-.425-.375T2.425 12q0-.275.15-.525T3 11.1l3.5-1.6L8.1 6q.125-.275.375-.425T9 5.425q.275 0 .525.15T9.9 6l1.6 3.5l3.5 1.6q.275.125.425.375t.15.525q0 .275-.15.525T15 12.9l-3.5 1.6L9.9 18q-.125.275-.375.425t-.525.15Z"/>
                      </svg>
                      <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
                        <path d="M12 21q-3.15 0-5.575-1.912T3.275 14.2q-.1-.375.15-.687t.675-.363q.4-.05.725.15t.45.6q.6 2.25 2.475 3.675T12 19q2.925 0 4.963-2.037T19 12t-2.037-4.962T12 5q-1.725 0-3.225.8T6.25 8H8q.425 0 .713.288T9 9t-.288.713T8 10H4q-.425 0-.712-.288T3 9V5q0-.425.288-.712T4 4t.713.288T5 5v1.35q1.275-1.6 3.113-2.475T12 3q1.875 0 3.513.713t2.85 1.924t1.925 2.85T21 12t-.712 3.513t-1.925 2.85t-2.85 1.925T12 21m1-9.4l2.5 2.5q.275.275.275.7t-.275.7t-.7.275t-.7-.275l-2.8-2.8q-.15-.15-.225-.337T11 11.975V8q0-.425.288-.712T12 7t.713.288T13 8z"/>
                      </svg>
                    </span>
                    <span class="project-body">
                      <strong class="project-title-text">{{ project.name }}</strong>
                      <span v-if="project.description" class="project-desc">{{ project.description }}</span>
                      <span v-if="project.tags.length" class="project-tags">
                        <em v-for="(tag, tagIndex) in project.tags" :key="'project-tag-' + tagIndex">{{ tag }}</em>
                      </span>
                    </span>
                  </component>
                </div>

                <p class="projects-more"><strong>未完待续</strong>，还有一些想法正在慢慢打磨，准备好后再补进来。</p>
              </section>

              <!-- 开源致谢：来自公开配置 aboutCredits，空值不渲染 -->
              <section v-if="creditItems.length" class="about-card">
                <div class="about-card-head">
                  <div class="about-head-icon">
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                         stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"
                         aria-hidden="true">
                      <path d="M12 19.4s-7.2-4.3-7.2-9A4.2 4.2 0 0 1 12 7.6a4.2 4.2 0 0 1 7.2 2.8c0 4.7-7.2 9-7.2 9z"/>
                    </svg>
                  </div>
                  <div>
                    <div class="about-card-title">开源致谢</div>
                  </div>
                </div>

                <ul class="credit-list">
                  <li v-for="(item, index) in creditItems" :key="'credit-' + index">
                    <component :is="item.url ? 'a' : 'div'"
                               class="credit-item"
                               :href="item.url || undefined"
                               :target="item.url ? '_blank' : undefined"
                               rel="noopener noreferrer">
                      <span class="credit-main">
                        <span class="credit-name">{{ item.name }}</span>
                        <span v-if="item.description" class="credit-desc">{{ item.description }}</span>
                      </span>
                      <svg v-if="item.url" class="credit-arrow" viewBox="0 0 24 24" width="14" height="14"
                           fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"
                           stroke-linejoin="round" aria-hidden="true">
                        <path d="M7 17 17 7"/>
                        <path d="M9 7h8v8"/>
                      </svg>
                    </component>
                  </li>
                </ul>
              </section>
            </div>

            <!-- 侧列：关注、联系、近况 -->
            <div class="about-col about-col--side">
              <section v-if="interestDesc || interestTagsList.length || hasFocus" class="about-card">
                <div class="about-card-head">
                  <div class="about-head-icon">
                    <svg viewBox="0 0 24 24" width="17" height="17" aria-hidden="true">
                      <path d="m8.375 16.25l5.05-1.45q.5-.15.863-.513t.512-.862l1.45-5.05q.075-.275-.137-.488t-.488-.137l-5.05 1.45q-.5.15-.862.513t-.513.862l-1.45 5.05q-.075.275.138.488t.487.137M12 13.5q-.625 0-1.062-.437T10.5 12t.438-1.062T12 10.5t1.063.438T13.5 12t-.437 1.063T12 13.5m0 8.5q-2.075 0-3.9-.788t-3.175-2.137T2.788 15.9T2 12t.788-3.9t2.137-3.175T8.1 2.788T12 2t3.9.788t3.175 2.137T21.213 8.1T22 12t-.788 3.9t-2.137 3.175t-3.175 2.138T12 22"
                            fill="currentColor"/>
                    </svg>
                  </div>
                  <div class="about-card-title">正在关注</div>
                </div>

                <p v-if="interestDesc" class="interest-desc">{{ interestDesc }}</p>
                <!-- 优先展示后台配置的关注标签；未配置时回退为自动汇总的分类与标签 -->
                <div v-if="interestTagsList.length" class="chip-row">
                  <span v-for="tag in interestTagsList" :key="'interest-' + tag"
                        class="chip chip--static">{{ tag }}</span>
                </div>
                <div v-else-if="hasFocus" class="chip-row">
                  <button v-for="sort in focusCategories"
                          :key="'sort-' + sort.id"
                          type="button"
                          class="chip"
                          @click="openSort(sort)">
                    {{ sort.sortName }}
                  </button>
                  <button v-for="label in focusLabels"
                          :key="'label-' + label.sortId + '-' + label.id"
                          type="button"
                          class="chip"
                          @click="openLabel(label)">
                    {{ label.labelName }}
                  </button>
                </div>
              </section>

              <!-- 技术轨迹：优先后台配置 techStack，留空时回退公开配置 aboutTechStack -->
              <section v-if="techStackList.length || techNote" class="about-card">
                <div class="about-card-head">
                  <div class="about-head-icon">
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="currentColor" aria-hidden="true">
                      <path d="M4 20q-.825 0-1.412-.587T2 18V6q0-.825.588-1.412T4 4h16q.825 0 1.413.588T22 6v12q0 .825-.587 1.413T20 20zm0-2h16V8H4zm4.675-5l-1.9-1.9q-.3-.3-.288-.7t.313-.7q.3-.275.7-.287t.7.287l2.6 2.6q.3.3.3.7t-.3.7l-2.6 2.6q-.275.275-.687.288T6.8 16.3q-.275-.275-.275-.7t.275-.7zM13 17q-.425 0-.712-.288T12 16t.288-.712T13 15h4q.425 0 .713.288T18 16t-.288.713T17 17z"/>
                    </svg>
                  </div>
                  <div class="about-card-title">技术轨迹</div>
                </div>

                <div v-if="techStackList.length" class="chip-row">
                  <span v-for="(tech, index) in techStackList" :key="tech + '-' + index"
                        class="chip chip--static">{{ tech }}</span>
                </div>
                <p v-if="techNote" class="tech-note">{{ techNote }}</p>
              </section>

              <!-- 保持联系：只列公开联系方式 -->
              <section v-if="socials.length" class="about-card">
                <div class="about-card-head">
                  <div class="about-head-icon">
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                         stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"
                         aria-hidden="true">
                      <rect x="3" y="5.2" width="18" height="13.6" rx="3"/>
                      <path d="M4.4 7.4 12 12.9l7.6-5.5"/>
                    </svg>
                  </div>
                  <div>
                    <div class="about-card-title">保持联系</div>
                  </div>
                </div>

                <ul class="contact-list">
                  <li v-for="item in socials" :key="item.key">
                    <a class="contact-item" :href="item.href" target="_blank" rel="noopener noreferrer"
                       :title="item.label + '：' + item.value">
                      <span class="contact-icon">
                        <svg v-if="item.key === 'github'" viewBox="0 0 16 16" width="15" height="15"
                             fill="currentColor" aria-hidden="true">
                          <path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0 0 16 8c0-4.42-3.58-8-8-8z"/>
                        </svg>
                        <svg v-else-if="item.key === 'gitee'" viewBox="0 0 16 16" width="15" height="15"
                             fill="currentColor" fill-rule="evenodd" aria-hidden="true">
                          <path d="M0 8a8 8 0 1 0 16 0a8 8 0 1 0-16 0ZM3.82 2.82H12.18A1 1 0 0 1 13.18 3.82V4.21A0.5 0.5 0 0 1 12.68 4.71H5.21A0.5 0.5 0 0 0 4.71 5.21V10.79A0.5 0.5 0 0 0 5.21 11.29H10.79A0.5 0.5 0 0 0 11.29 10.79V9.91A0.5 0.5 0 0 0 10.79 9.41H8.03A0.5 0.5 0 0 1 7.53 8.91V8.03A0.5 0.5 0 0 1 8.03 7.53H12.68A0.5 0.5 0 0 1 13.18 8.03V12.18A1 1 0 0 1 12.18 13.18H3.82A1 1 0 0 1 2.82 12.18V3.82A1 1 0 0 1 3.82 2.82Z"/>
                        </svg>
                        <svg v-else-if="item.key === 'bilibili'" viewBox="3 3 18 17" width="15" height="15"
                             fill="currentColor" aria-hidden="true">
                          <path d="M7.2 3.2 9 5h6l1.8-1.8 1.4 1.4L17 6h1.5A2.5 2.5 0 0 1 21 8.5v9A2.5 2.5 0 0 1 18.5 20h-13A2.5 2.5 0 0 1 3 17.5v-9A2.5 2.5 0 0 1 5.5 6H7L5.8 4.6l1.4-1.4zM5.5 8a.5.5 0 0 0-.5.5v9c0 .28.22.5.5.5h13a.5.5 0 0 0 .5-.5v-9a.5.5 0 0 0-.5-.5h-13z"/>
                          <circle cx="9" cy="12" r="1.2"/>
                          <circle cx="15" cy="12" r="1.2"/>
                        </svg>
                        <i v-else class="fa fa-envelope-o" aria-hidden="true"></i>
                      </span>
                      <span class="contact-label">{{ item.label }}</span>
                      <span class="contact-value">{{ item.value }}</span>
                    </a>
                  </li>
                </ul>
              </section>

              <!-- 服务器状态：数据来自后端 5 秒缓存采样，只展示真实容量与使用率 -->
              <section class="about-card">
                <div class="about-card-head">
                  <div class="about-head-icon">
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                         stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"
                         aria-hidden="true">
                      <path d="M7.4 18.2h9.8a4 4 0 0 0 .5-7.97A6 6 0 0 0 6.2 9.4a4.4 4.4 0 0 0 1.2 8.8z"/>
                    </svg>
                  </div>
                  <div>
                    <div class="about-card-title">服务器状态</div>
                  </div>
                  <div class="server-state" role="status">
                    <span class="server-dot" :class="'server-dot--' + serverStatus" aria-hidden="true"></span>
                    <span class="server-state-text">{{ serverStatusText }}</span>
                  </div>
                </div>

                <ul v-if="serverMetrics" class="server-metric-list">
                  <li v-if="hasCpuMetric" class="server-metric">
                    <span class="server-metric-icon" aria-hidden="true">
                      <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor"
                           stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                        <rect x="6.2" y="6.2" width="11.6" height="11.6" rx="2.4"/>
                        <rect x="9.6" y="9.6" width="4.8" height="4.8" rx="1"/>
                        <path d="M9.4 3.2v3M14.6 3.2v3M9.4 17.8v3M14.6 17.8v3M3.2 9.4h3M3.2 14.6h3M17.8 9.4h3M17.8 14.6h3"/>
                      </svg>
                    </span>
                    <div class="server-metric-body">
                      <div class="server-metric-top">
                        <div class="server-metric-text">
                          <div class="server-metric-title">处理器</div>
                          <div class="server-metric-sub">{{ cpuSubtitle }}</div>
                        </div>
                        <span class="server-metric-percent">{{ percentText(serverMetrics.cpuUsage) }}</span>
                      </div>
                      <div class="server-metric-bar">
                        <span :style="{width: barWidth(serverMetrics.cpuUsage)}"></span>
                      </div>
                    </div>
                  </li>

                  <li class="server-metric">
                    <span class="server-metric-icon" aria-hidden="true">
                      <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor"
                           stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                        <rect x="3.4" y="7" width="17.2" height="10" rx="2"/>
                        <path d="M7.2 10.4h.01M7.2 13.6h.01M10.2 10.4h6.6M10.2 13.6h6.6"/>
                        <path d="M6.4 17v2.4M12 17v2.4M17.6 17v2.4"/>
                      </svg>
                    </span>
                    <div class="server-metric-body">
                      <div class="server-metric-top">
                        <div class="server-metric-text">
                          <div class="server-metric-title">内存</div>
                          <div class="server-metric-sub">{{ memorySubtitle }}</div>
                        </div>
                        <span class="server-metric-percent">{{ percentText(serverMetrics.memUsage) }}</span>
                      </div>
                      <div class="server-metric-bar">
                        <span :style="{width: barWidth(serverMetrics.memUsage)}"></span>
                      </div>
                    </div>
                  </li>

                  <li class="server-metric">
                    <span class="server-metric-icon" aria-hidden="true">
                      <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor"
                           stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                        <ellipse cx="12" cy="6.4" rx="7.2" ry="2.9"/>
                        <path d="M4.8 6.4v11.2c0 1.6 3.2 2.9 7.2 2.9s7.2-1.3 7.2-2.9V6.4"/>
                        <path d="M4.8 12c0 1.6 3.2 2.9 7.2 2.9s7.2-1.3 7.2-2.9"/>
                      </svg>
                    </span>
                    <div class="server-metric-body">
                      <div class="server-metric-top">
                        <div class="server-metric-text">
                          <div class="server-metric-title">存储</div>
                          <div class="server-metric-sub">{{ diskSubtitle }}</div>
                        </div>
                        <span class="server-metric-percent">{{ percentText(serverMetrics.diskUsage) }}</span>
                      </div>
                      <div class="server-metric-bar">
                        <span :style="{width: barWidth(serverMetrics.diskUsage)}"></span>
                      </div>
                    </div>
                  </li>

                  <!-- 系统版本/内核已从接口移除（避免暴露机器指纹），取不到就不渲染这张卡片 -->
                  <li v-if="systemSubtitle" class="server-metric server-metric--plain">
                    <span class="server-metric-icon" aria-hidden="true">
                      <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor"
                           stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                        <rect x="3.4" y="5.2" width="17.2" height="13.6" rx="2"/>
                        <path d="M3.4 9.2h17.2"/>
                        <path d="M7 7.2h.01M9.6 7.2h.01"/>
                      </svg>
                    </span>
                    <div class="server-metric-body">
                      <div class="server-metric-top">
                        <div class="server-metric-text">
                          <div class="server-metric-title">系统</div>
                          <div class="server-metric-sub">{{ systemSubtitle }}</div>
                        </div>
                      </div>
                    </div>
                  </li>
                </ul>

                <div class="server-meta">
                  <span>实时刷新 · 最近更新 {{ serverCheckedAt || "--:--:--" }} · 每 {{ pollSeconds }} 秒检查一次</span>
                </div>
              </section>

              <!-- 魔改日记：取博客日志里分类为重大更新/功能迭代的重要条目，取不到不渲染 -->
              <section v-if="diaryItems.length" id="blog-log" class="about-card">
                <div class="about-card-head">
                  <div class="about-head-icon">
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                         stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"
                         aria-hidden="true">
                      <path d="M5.4 4.6h13.2v14.8H5.4z"/>
                      <path d="M8.6 8.4h6.8M8.6 12h6.8M8.6 15.6h4.2"/>
                    </svg>
                  </div>
                  <div>
                    <div class="about-card-title">魔改日记</div>
                  </div>
                </div>

                <ul class="timeline">
                  <li v-for="(item, index) in diaryItems" :key="'log-' + index">
                    <div v-if="item.date" class="timeline-date">{{ item.date }}</div>
                    <div class="timeline-title">{{ item.title }}</div>
                    <p v-if="item.description" class="timeline-desc">{{ item.description }}</p>
                  </li>
                </ul>
              </section>

            </div>
          </div>

          <section class="about-card profile-footer">
            <div class="profile-footer-eyebrow">OPEN SOURCE, OPEN CHANNEL</div>
            <div class="profile-footer-row">
              <p class="profile-footer-text">如果你也在把想法变成东西，欢迎来坐坐。</p>
              <button type="button" class="profile-footer-link" @click="$router.push('/favorite')">
                认识友链
              </button>
            </div>
          </section>
        </main>

        <!-- 右栏：仅宽屏出现，与归档页同一套侧栏模块 -->
        <aside class="about-rail" aria-label="关于页右栏">
          <ArchiveSidebar :articles="articles"></ArchiveSidebar>
        </aside>
      </div>

      <!-- 页脚 -->
      <MyFooter></MyFooter>
    </div>
  </div>
</template>

<script>
  // 关于页正文与自定义标签样式按需加载
  import "../assets/css/markdown-highlight.css";
  import "../assets/css/joe-components.css";
  import TwoPoem from "../components/common/TwoPoem.vue";
  import MyFooter from "../components/common/MyFooter.vue";
  import MyAside from "../components/common/MyAside.vue";
  import ArchiveSidebar from "../components/common/ArchiveSidebar.vue";
  import MarkdownIt from "markdown-it";
  import multimdTable from "markdown-it-multimd-table";
  import { fetchAllArticles } from "../utils/article";
  import { sharedGet } from "../utils/sharedGet";

  export default {
    components: {
      TwoPoem,
      MyFooter,
      MyAside,
      ArchiveSidebar
    },
    data() {
      return {
        articles: [],
        serverStatus: "checking",
        serverCheckedAt: "",
        serverMetrics: null,
        // 前端每 5 秒刷新一次，后端本身也有 5 秒缓存，不会把系统采样打成高频请求
        pollSeconds: 5,
        serverTimer: null,
        navItems: [
          {key: "about", label: "个人资料", path: "/about", icon: "user"},
          {key: "blog", label: "博客日志", path: "/blog-log", icon: "clock"},
          {key: "friends", label: "友链", path: "/favorite", icon: "link"},
          {key: "moments", label: "朋友圈", path: "/moments", icon: "moments"}
        ],
        friendCount: 0,
        // 项目卡片主题色循环：blue / mint / gold / violet
        projectColors: ["blue", "mint", "gold", "violet"],
        // 博客日志原始数据，供「魔改日记」挑选重要条目
        blogLogList: []
      }
    },
    computed: {
      webInfo() {
        return this.$store.state.webInfo || {};
      },
      bossInfo() {
        return this.$store.state.bossInfo || {};
      },
      sortInfo() {
        return this.$store.state.sortInfo || [];
      },
      sysConfig() {
        return this.$store.state.sysConfig || {};
      },
      ownerName() {
        if (!this.$common.isEmpty(this.bossInfo.username)) {
          return this.bossInfo.username;
        }
        return this.$common.isEmpty(this.webInfo.webName) ? "站长" : this.webInfo.webName;
      },
      ownerAvatar() {
        if (!this.$common.isEmpty(this.bossInfo.avatar)) {
          return this.bossInfo.avatar;
        }
        if (!this.$common.isEmpty(this.webInfo.avatar)) {
          return this.webInfo.avatar;
        }
        return "/images/default-avatar.webp";
      },
      siteName() {
        return this.$common.isEmpty(this.webInfo.webName) ? "" : this.webInfo.webName;
      },
      // 大标题优先用站点名，没有站点名时回退主理人名
      heroTitle() {
        return this.siteName || this.ownerName;
      },
      siteHost() {
        return typeof window !== "undefined" && window.location ? window.location.host : "";
      },
      identityLine() {
        return this.ownerName + " · 主理人";
      },
      // 个人卡片身份行：后台可覆盖，留空时用「站长名 · 主理人」
      profileHandleText() {
        return this.$common.isEmpty(this.webInfo.profileHandle)
          ? this.identityLine
          : String(this.webInfo.profileHandle).trim();
      },
      // 一句话定位：优先站长资料里的自我介绍，其次站点简介
      tagline() {
        if (!this.$common.isEmpty(this.bossInfo.introduction)) {
          return this.bossInfo.introduction;
        }
        return this.$common.isEmpty(this.webInfo.description) ? "" : this.webInfo.description;
      },
      // 个人卡片一句话简介：后台可覆盖，留空时用站长签名/站点描述
      profileLeadText() {
        return this.$common.isEmpty(this.webInfo.profileLead)
          ? this.tagline
          : String(this.webInfo.profileLead).trim();
      },
      // 站点简介与站点名重复时不重复展示
      siteIntroLine() {
        const description = this.webInfo.description;
        if (this.$common.isEmpty(description) || description === this.webInfo.webName) {
          return "";
        }
        return description;
      },
      latestArticle() {
        return this.articles.length ? this.articles[0] : null;
      },
      // 状态行：取最近一篇文章的更新时间
      lastActiveText() {
        if (!this.latestArticle || this.$common.isEmpty(this.latestArticle.createTime)) {
          return "";
        }
        return "最近活跃于 " + this.dateOnly(this.latestArticle.createTime);
      },
      // 个人卡片状态行：后台可覆盖，留空时回退最近活跃时间
      profileStatusText() {
        return this.$common.isEmpty(this.webInfo.profileStatus)
          ? this.lastActiveText
          : String(this.webInfo.profileStatus).trim();
      },
      // 只在后台配置了合法 GitHub 地址时才渲染主按钮
      githubUrl() {
        return this.isUrl(this.webInfo.github) ? this.webInfo.github.trim() : "";
      },
      focusCategories() {
        return this.sortInfo
          .filter((sort) => Number(sort.countOfSort) > 0)
          .map((sort) => ({
            id: sort.id,
            sortName: sort.sortName,
            countOfSort: sort.countOfSort
          }));
      },
      focusLabels() {
        const labels = [];
        this.sortInfo.forEach((sort) => {
          if (!Array.isArray(sort.labels)) {
            return;
          }
          sort.labels.forEach((label) => {
            if (Number(label.countOfLabel) > 0) {
              labels.push({
                id: label.id,
                sortId: sort.id,
                labelName: label.labelName
              });
            }
          });
        });
        return labels;
      },
      hasFocus() {
        return this.focusCategories.length > 0 || this.focusLabels.length > 0;
      },
      // 关于页「正在关注」：后台可配置的一句话简介与自由标签
      interestDesc() {
        return this.$common.isEmpty(this.webInfo.interestDesc) ? "" : String(this.webInfo.interestDesc).trim();
      },
      interestTagsList() {
        const raw = this.webInfo.interestTags;
        if (this.$common.isEmpty(raw)) {
          return [];
        }
        return String(raw)
          .split(/[，,、\s]+/)
          .map((tag) => tag.trim())
          .filter(Boolean);
      },
      // 关于页 README 卡片：后台可配置，留空时回退默认内容
      readmeQuote() {
        return this.$common.isEmpty(this.webInfo.readmeQuote)
          ? "物物而不物于物，念念而不念于念。"
          : String(this.webInfo.readmeQuote).trim();
      },
      readmeMeta() {
        return this.$common.isEmpty(this.webInfo.readmeMeta)
          ? "公开 · 持续更新"
          : String(this.webInfo.readmeMeta).trim();
      },
      readmeAuthorAvatar() {
        return this.$common.isEmpty(this.webInfo.readmeAuthorAvatar)
          ? this.ownerAvatar
          : String(this.webInfo.readmeAuthorAvatar).trim();
      },
      readmeAuthorName() {
        return this.$common.isEmpty(this.webInfo.readmeAuthorName)
          ? this.ownerName
          : String(this.webInfo.readmeAuthorName).trim();
      },
      readmeAuthorRole() {
        return this.$common.isEmpty(this.webInfo.readmeAuthorRole)
          ? "独立开发者 · 博客作者"
          : String(this.webInfo.readmeAuthorRole).trim();
      },
      readmeAuthorBio() {
        return this.$common.isEmpty(this.webInfo.readmeAuthorBio)
          ? (this.tagline || "记录技术实践、工具复盘与生活思考，欢迎来坐坐。")
          : String(this.webInfo.readmeAuthorBio).trim();
      },
      // 正文 Markdown：后台配置优先；留空时用旧的「关于我 / 关于本站 / 技术栈」字段拼一份同构默认内容
      readmeMarkdownSource() {
        if (!this.$common.isEmpty(this.webInfo.readmeMarkdown)) {
          return String(this.webInfo.readmeMarkdown);
        }
        const escape = (value) => String(value || "")
          .replace(/&/g, "&amp;")
          .replace(/</g, "&lt;")
          .replace(/>/g, "&gt;")
          .replace(/"/g, "&quot;");
        const aboutMe = this.$common.isEmpty(this.webInfo.readmeAboutMe)
          ? this.tagline
          : String(this.webInfo.readmeAboutMe).trim();
        const aboutSite = this.$common.isEmpty(this.webInfo.readmeAboutSite)
          ? this.siteIntroLine
          : String(this.webInfo.readmeAboutSite).trim();
        const tech = this.$common.isEmpty(this.webInfo.readmeTech)
          ? '本站前端使用 <span class="profile-tech-pill">Vue 3</span> 与 <span class="profile-tech-pill">Element Plus</span>，'
            + '后端使用 <span class="profile-tech-pill">Spring Boot 2.7</span> 与 <span class="profile-tech-pill">MyBatis-Plus</span>，'
            + '数据存储使用 <span class="profile-tech-pill">MySQL 8</span>。'
          : String(this.webInfo.readmeTech).trim();
        const name = escape(this.readmeAuthorName);
        const site = escape(this.siteName || this.ownerName);
        const avatar = escape(this.readmeAuthorAvatar);
        // 悬浮卡头像固定 48px：Gravatar 类地址按 1x/2x/3x 给 srcset，上传图直接原图
        const avatarSet = escape(this.$avatar.srcSet(this.readmeAuthorAvatar, 48));
        const avatarSetAttr = avatarSet ? ' srcset="' + avatarSet + '"' : '';
        const authorCard = '<span class="profile-author-trigger" tabindex="0" aria-describedby="profile-author-tooltip">' + name
          + '<span class="profile-author-tooltip" id="profile-author-tooltip" role="tooltip">'
          + '<img src="' + avatar + '"' + avatarSetAttr + ' alt="" width="48" height="48" loading="lazy">'
          + '<span class="profile-author-tooltip__copy"><strong>' + name + '</strong>'
          + '<span class="profile-author-tooltip__role">' + escape(this.readmeAuthorRole) + '</span>'
          + '<span class="profile-author-tooltip__bio">' + escape(this.readmeAuthorBio) + '</span></span></span></span>';
        const siteCard = '<span class="profile-about-wordmark" tabindex="0" aria-describedby="profile-site-tooltip">' + site
          + '<span class="profile-author-tooltip profile-author-tooltip--site" id="profile-site-tooltip" role="tooltip">'
          + '<img src="' + avatar + '"' + avatarSetAttr + ' alt="" width="48" height="48" loading="lazy">'
          + '<span class="profile-author-tooltip__copy"><strong>' + site + '</strong>'
          + '<span class="profile-author-tooltip__role">个人博客 · ' + escape(this.siteHost) + '</span>'
          + '<span class="profile-author-tooltip__bio">' + escape(this.tagline || this.readmeAuthorBio) + '</span></span></span></span>';
        return [
          "## 关于我 / About Me",
          "",
          "大家好，我是 " + authorCard + "，欢迎来到 " + siteCard + " 的小窝。",
          "",
          aboutMe || "站长还没有填写个人简介。",
          "",
          "## 关于本站",
          "",
          aboutSite || "这个站点还在慢慢补充内容。",
          "",
          "### 这个站点的技术栈",
          "",
          tech
        ].join("\n");
      },
      readmeHtml() {
        const md = new MarkdownIt({html: true}).use(multimdTable);
        const html = md.render(this.readmeMarkdownSource);
        // 标题补 id 与 # 锚点（悬停标题时显示）
        const doc = new DOMParser().parseFromString(html, "text/html");
        const usedIds = {};
        Array.from(doc.body.querySelectorAll("h1, h2, h3, h4, h5, h6")).forEach((heading) => {
          let base = (heading.textContent || "")
            .trim()
            .toLowerCase()
            .replace(/[\\/]/g, "")
            .replace(/\s+/g, "-")
            .replace(/[^\p{L}\p{N}\-]/gu, "") || "section";
          let id = base;
          let seq = 2;
          while (usedIds[id]) {
            id = base + "-" + seq;
            seq += 1;
          }
          usedIds[id] = true;
          heading.setAttribute("id", id);
          const anchor = doc.createElement("a");
          anchor.className = "anchor";
          anchor.setAttribute("href", "#" + id);
          const icon = doc.createElement("span");
          icon.className = "anchor-icon";
          icon.textContent = "#";
          anchor.appendChild(icon);
          heading.appendChild(anchor);
        });
        return this.$common.sanitizeHtml(doc.body.innerHTML);
      },
      // 技术轨迹：优先后台配置的标签，留空时回退 aboutTechStack 公开配置
      techStackList() {
        const raw = this.webInfo.techStack;
        if (!this.$common.isEmpty(raw)) {
          return String(raw)
            .split(/[，,、]+/)
            .map((tech) => tech.trim())
            .filter(Boolean);
        }
        return this.techStackItems;
      },
      techNote() {
        return this.$common.isEmpty(this.webInfo.techNote) ? "" : String(this.webInfo.techNote).trim();
      },
      // aboutTechStack：JSON 数组或每行一项的纯文本
      techStackItems() {
        return this.parseConfigList("aboutTechStack")
          .map((item) => {
            if (typeof item === "string") {
              return item.trim();
            }
            if (item && typeof item === "object" && !this.$common.isEmpty(item.name)) {
              return String(item.name).trim();
            }
            return "";
          })
          .filter(Boolean);
      },
      // aboutCredits：每行「名称|说明|链接」，也兼容 JSON 数组
      creditItems() {
        return this.parseConfigList("aboutCredits")
          .map((item) => {
            if (typeof item === "string") {
              const parts = item.split("|").map((part) => part.trim()).filter(Boolean);
              if (!parts.length) {
                return null;
              }
              let description = "";
              let url = "";
              parts.slice(1).forEach((part) => {
                if (this.isUrl(part)) {
                  url = part;
                } else if (!description) {
                  description = part;
                }
              });
              return {name: parts[0], description, url};
            }
            if (item && typeof item === "object" && !this.$common.isEmpty(item.name)) {
              return {
                name: String(item.name).trim(),
                description: this.$common.isEmpty(item.description) ? "" : String(item.description).trim(),
                url: this.isUrl(item.url) ? String(item.url).trim() : ""
              };
            }
            return null;
          })
          .filter(Boolean);
      },
      // 魔改日记：从博客日志（changelog 表）里挑重大更新/功能迭代的重要条目，最多 5 条
      diaryItems() {
        return this.blogLogList
          .filter((item) => {
            const kind = String(item.kind || "").trim();
            return kind === "重大更新" || kind === "功能迭代";
          })
          .slice(0, 5)
          .map((item) => ({
            date: String(item.logDate || "").slice(0, 10).replace(/-/g, "."),
            title: item.title || "",
            description: item.summary || ""
          }))
          .filter((item) => item.title);
      },
      // aboutProjects：每行「名称|说明|标签1/标签2|链接|状态」，也兼容 JSON 数组
      projectItems() {
        return this.parseConfigList("aboutProjects").map((item) => {
          if (typeof item === "string") {
            const parts = item.split("|").map((part) => part.trim());
            if (!parts[0]) {
              return null;
            }
            const tags = (parts[2] || "")
              .split(/[\/、,，]/)
              .map((tag) => tag.trim())
              .filter(Boolean);
            const url = parts.slice(3).find((part) => this.isUrl(part)) || "";
            const status = parts.slice(3).find((part) => part && part !== url) || "";
            return {name: parts[0], description: parts[1] || "", tags, url, status};
          }
          if (item && typeof item === "object" && !this.$common.isEmpty(item.name)) {
            let tags = [];
            if (Array.isArray(item.tags)) {
              tags = item.tags.map((tag) => String(tag).trim()).filter(Boolean);
            } else if (!this.$common.isEmpty(item.tags)) {
              tags = String(item.tags).split(/[\/、,，]/).map((tag) => tag.trim()).filter(Boolean);
            }
            return {
              name: String(item.name).trim(),
              description: this.$common.isEmpty(item.description) ? "" : String(item.description).trim(),
              tags,
              url: this.isUrl(item.url) ? String(item.url).trim() : "",
              status: this.$common.isEmpty(item.status) ? "" : String(item.status).trim()
            };
          }
          return null;
        }).filter(Boolean);
      },
      serverStatusText() {
        return {checking: "检查中", online: "在线", offline: "离线"}[this.serverStatus] || "未知";
      },
      // 处理器：核数与使用率都拿不到时整行不渲染，不显示「--」或「未知」占位
      hasCpuMetric() {
        if (!this.serverMetrics) {
          return false;
        }
        return this.serverMetrics.cpuCores !== null || this.serverMetrics.cpuUsage !== null;
      },
      // 处理器：核数 + 型号，型号过长时由 CSS 省略
      cpuSubtitle() {
        if (!this.serverMetrics) {
          return "";
        }
        const cores = this.isNumber(this.serverMetrics.cpuCores) ? this.serverMetrics.cpuCores : null;
        const model = this.serverMetrics.cpuModel || "";
        if (cores === null) {
          return model;
        }
        return model ? cores + " vCPU · " + model : cores + " vCPU";
      },
      // 内存：已用 / 总量 · 可用
      memorySubtitle() {
        const metric = this.serverMetrics;
        if (!metric || !this.isNumber(metric.memTotal)) {
          return "";
        }
        const text = this.formatBytes(metric.memUsed) + " / " + this.formatBytes(metric.memTotal);
        return this.isNumber(metric.memAvailable)
          ? text + " · 可用 " + this.formatBytes(metric.memAvailable)
          : text;
      },
      // 存储：已用 / 总量
      diskSubtitle() {
        const metric = this.serverMetrics;
        if (!metric || !this.isNumber(metric.diskTotal)) {
          return "";
        }
        return this.formatBytes(metric.diskUsed) + " / " + this.formatBytes(metric.diskTotal);
      },
      systemSubtitle() {
        return this.serverMetrics && this.serverMetrics.osName
          ? this.serverMetrics.osName
          : "";
      },
      // 只把确实可用的公开链接展示出来，配置为空或格式不对的字段不渲染
      socials() {
        const items = [];
        const push = (key, label, value) => {
          if (this.isUrl(value)) {
            items.push({key, label, value: this.displayHost(value), href: value.trim()});
          }
        };
        push("github", "GitHub", this.webInfo.github);
        push("bilibili", "Bilibili", this.webInfo.bilibili);
        if (this.isEmail(this.webInfo.email)) {
          items.push({
            key: "email",
            label: "邮箱",
            value: this.webInfo.email.trim(),
            href: "mailto:" + this.webInfo.email.trim()
          });
        }
        return items;
      }
    },
    created() {
      this.getArticles();
      this.getFriendCount();
      this.getBlogLog();
      this.checkServerStatus();
    },
    watch: {
      // 已在关于页时，路由 hash 变化要滚到对应区块
      "$route.hash"(hash) {
        if (this.$route.path === "/about" && hash) {
          this.scrollToAnchor(hash.replace(/^#/, ""));
        }
      },
    },
    mounted() {
      // 深链：/about#blog-log 进来时滚到对应区块
      if (this.$route.hash) {
        this.scrollToAnchor(this.$route.hash.replace(/^#/, ""));
      }
      // 页面在后台标签页时不轮询，回来时立即补一次
      this.serverTimer = setInterval(() => {
        if (!document.hidden) {
          this.checkServerStatus(true);
        }
      }, this.pollSeconds * 1000);
    },
    beforeUnmount() {
      if (this.serverTimer) {
        clearInterval(this.serverTimer);
        this.serverTimer = null;
      }
    },
    methods: {
      // 友链数量：复用公开的友链列表接口，失败时不显示计数
      getFriendCount() {
        this.$http.get(this.$constant.baseURL + "/webInfo/listFriend")
          .then((res) => {
            this.friendCount = Array.isArray(res.data) ? res.data.length : 0;
          })
          .catch(() => {
            this.friendCount = 0;
          });
      },
      // 魔改日记的数据源：博客日志（changelog 表），取不到时保持为空、卡片不渲染
      getBlogLog() {
        sharedGet(this.$http, this.$constant.baseURL + "/webInfo/listChangelog")
          .then((res) => {
            this.blogLogList = Array.isArray(res.data) ? res.data : [];
          })
          .catch(() => {
            this.blogLogList = [];
          });
      },
      // 页签：普通路由跳转；带 hash 的做同页锚点滚动
      goTab(item) {
        if (this.$route.path === item.path && !this.$route.hash) {
          return;
        }
        if (item.hash) {
          if (this.$route.path !== item.path) {
            this.$router.push({path: item.path, hash: "#" + item.hash});
          } else {
            this.scrollToAnchor(item.hash);
          }
          return;
        }
        this.$router.push(item.path);
      },
      isTabActive(item) {
        if (item.hash) {
          return this.$route.path === item.path && this.$route.hash === "#" + item.hash;
        }
        return this.$route.path === item.path && !this.$route.hash;
      },
      scrollToAnchor(id) {
        this.$nextTick(() => {
          const element = document.getElementById(id);
          if (element) {
            element.scrollIntoView({behavior: "smooth", block: "start"});
          }
        });
      },
      // 配置支持 JSON 数组，或按行分隔的纯文本
      parseConfigList(key) {
        const raw = this.sysConfig[key];
        if (this.$common.isEmpty(raw)) {
          return [];
        }
        const text = String(raw).trim();
        if (text.startsWith("[")) {
          try {
            const list = JSON.parse(text);
            return Array.isArray(list) ? list : [];
          } catch (e) {
            return [];
          }
        }
        return text.split(/\r?\n/).map((line) => line.trim()).filter(Boolean);
      },
      // 用只读公开接口取服务器状态；silent=true 时用于定时刷新，不闪「检查中」
      checkServerStatus(silent) {
        if (!silent) {
          this.serverStatus = "checking";
        }
        this.$http.get(this.$constant.baseURL + "/webInfo/serverStatus")
          .then((res) => {
            const data = res && res.data ? res.data : null;
            this.serverStatus = "online";
            this.serverMetrics = this.normalizeServerMetrics(data);
            this.serverCheckedAt = this.displayCheckedAt(data && data.checkedAt);
          })
          .catch(() => {
            this.serverStatus = "offline";
            this.serverMetrics = null;
            this.serverCheckedAt = this.nowTime();
          });
      },
      // 只接受真实数值，字段缺失或类型不对就当作没有，不用估算值兜底
      normalizeServerMetrics(data) {
        if (!data || typeof data !== "object") {
          return null;
        }
        const cpuModel = typeof data.cpuModel === "string" ? data.cpuModel.trim() : "";
        const osName = typeof data.osName === "string" ? data.osName.trim() : "";
        const metrics = {
          cpuCores: this.isNumber(data.cpuCores) && data.cpuCores > 0 ? data.cpuCores : null,
          cpuModel: cpuModel === "未知" ? "" : cpuModel,
          cpuUsage: this.isNumber(data.cpuUsage) ? data.cpuUsage : null,
          memTotal: this.isNumber(data.memTotal) ? data.memTotal : null,
          memUsed: this.isNumber(data.memUsed) ? data.memUsed : null,
          memAvailable: this.isNumber(data.memAvailable) ? data.memAvailable : null,
          memUsage: this.isNumber(data.memUsage) ? data.memUsage : null,
          diskTotal: this.isNumber(data.diskTotal) ? data.diskTotal : null,
          diskUsed: this.isNumber(data.diskUsed) ? data.diskUsed : null,
          diskUsage: this.isNumber(data.diskUsage) ? data.diskUsage : null,
          osName: osName === "未知" ? "" : osName
        };
        if (metrics.cpuCores === null && metrics.memTotal === null && metrics.diskTotal === null && !metrics.osName) {
          return null;
        }
        return metrics;
      },
      isNumber(value) {
        return typeof value === "number" && Number.isFinite(value);
      },
      // 百分比文案：没有采样值时不显示，避免出现 NaN
      percentText(value) {
        return this.isNumber(value) ? value.toFixed(1) + "%" : "--";
      },
      barWidth(value) {
        if (!this.isNumber(value)) {
          return "0%";
        }
        return Math.max(0, Math.min(100, value)) + "%";
      },
      formatBytes(value) {
        const bytes = Number(value);
        if (!Number.isFinite(bytes) || bytes < 0) {
          return "--";
        }
        const gib = bytes / (1024 * 1024 * 1024);
        if (gib >= 1) {
          return gib.toFixed(1) + " GiB";
        }
        return (bytes / (1024 * 1024)).toFixed(1) + " MiB";
      },
      // 服务端返回的检查时间取时分秒；格式不认识就回落到本地检查时间
      displayCheckedAt(value) {
        const text = typeof value === "string" ? value.trim() : "";
        if (text.length >= 19) {
          return text.slice(11, 19);
        }
        return text || this.nowTime();
      },
      nowTime() {
        const date = new Date();
        const pad = (value) => String(value).padStart(2, "0");
        return pad(date.getHours()) + ":" + pad(date.getMinutes()) + ":" + pad(date.getSeconds());
      },
      getArticles() {
        fetchAllArticles(this.$http, this.$constant)
          .then((articles) => {
            this.articles = articles;
          })
          .catch(() => {
            this.articles = [];
          });
      },
      dateOnly(value) {
        const text = String(value || "");
        return text.length >= 10 ? text.slice(0, 10) : text;
      },
      isUrl(value) {
        return typeof value === "string" && /^https?:\/\/\S+$/i.test(value.trim());
      },
      isEmail(value) {
        return typeof value === "string" && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim());
      },
      displayHost(value) {
        try {
          return new URL(value.trim()).host.replace(/^www\./i, "");
        } catch (e) {
          return value.trim();
        }
      },
      openSort(sort) {
        this.$router.push({name: "category", params: {slug: sort.slug || String(sort.id)}});
      },
      openLabel(label) {
        this.$router.push({name: "tag", params: {slug: label.slug || String(label.id)}});
      },
      selectSort(sort) {
        this.$router.push({name: "category", params: {slug: sort.slug || String(sort.id)}});
      },
      selectArticle(articleSearch) {
        if (!this.$common.isEmpty(articleSearch)) {
          this.$router.push({path: "/"});
        }
      }
    }
  }
</script>

<style scoped>
  /* 尺寸以桌面根字号 16px 为基准换算 */

  .about-container {
    display: grid;
    grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: min(var(--ui-page-inline), var(--ui-page-width));
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    /* 悬浮作者卡片绝对定位可能伸出内容区，横向裁掉避免移动端出现横向滚动 */
    overflow-x: clip;
  }

  .about-aside {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-content: start;
    min-width: 0;
  }

  /* 页签锚点跳转时给吸顶导航留出位置 */
  #about-me,
  #blog-log {
    scroll-margin-top: 90px;
  }

  /* 右栏默认隐藏，宽屏才显示为第三列 */
  .about-rail {
    display: none;
    min-width: 0;
  }

  @media (min-width: 1280px) {
    .about-container {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .about-rail {
      display: grid;
      grid-template-columns: minmax(0, 1fr);
      gap: var(--ui-page-gap);
      align-content: start;
    }
  }

  .about-main {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    min-width: 0;
  }

  /* 卡片：1rem 圆角、1px 描边、弱阴影，深浅模式同一套 */
  .about-card {
    min-width: 0;
    padding: var(--ui-card-padding-y);
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  /* 个人头图 */
  .about-profile {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr) auto;
    align-items: center;
    gap: 18.4px;
    padding: clamp(17.6px, 2.5vw, 26.4px);
  }

  .profile-avatar {
    flex: none;
    width: 100px;
    height: 100px;
    padding: 3px;
    border: 1px solid var(--cardBorder);
    border-color: color-mix(in srgb, var(--ui-accent) 32%, var(--cardBorder));
    background: var(--subtleBg);
    box-shadow: none;
  }

  /* el-avatar 不自带 img 样式：图片按原始尺寸显示，比容器窄时右侧会露出容器底色方边。
     这里让图片铺满内容区并居中裁切，同时自身裁成圆形，任何比例都不露方形边缘。 */
  .profile-avatar :deep(img) {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
    object-position: center;
    border-radius: 50%;
  }

  .profile-body {
    min-width: 0;
  }

  .profile-kicker {
    display: flex;
    align-items: center;
    gap: 6.72px;
    font-size: 11.26px;
    font-weight: 780;
    letter-spacing: 0.12em;
    line-height: 1.3;
    text-transform: uppercase;
    color: var(--maxGreyFont);
  }

  .profile-kicker-dot {
    flex: none;
    width: 7.68px;
    height: 7.68px;
    border-radius: 50%;
    background: #34c759;
    box-shadow: 0 0 0 3.52px rgba(52, 199, 89, 0.14);
  }

  .profile-kicker > span {
    white-space: nowrap;
  }

  .profile-kicker-sep {
    color: var(--greyFontColor);
  }

  .profile-kicker-host {
    max-width: 18rem;
    overflow: hidden;
    letter-spacing: 0.04em;
    text-overflow: ellipsis;
    text-transform: none;
    color: var(--greyFontColor);
  }

  .profile-name {
    margin: 8.8px 0 0;
    font-size: clamp(29.92px, 3.52vw, 41.36px);
    font-family: var(--font-display);
    font-weight: 800;
    letter-spacing: -0.04em;
    line-height: 1.1;
    color: var(--fontColor);
    overflow-wrap: anywhere;
  }

  .profile-subtitle {
    margin: 4.8px 0 0;
    font-size: 15.84px;
    line-height: 1.5;
    color: var(--maxGreyFont);
  }

  .profile-tagline {
    max-width: 42rem;
    margin: 12px 0 0;
    font-size: 17.07px;
    line-height: 1.7;
    color: var(--maxGreyFont);
  }

  .profile-status {
    display: flex;
    align-items: center;
    gap: 7.68px;
    margin-top: 12px;
    font-size: 13.38px;
    line-height: 1.5;
    color: var(--maxGreyFont);
  }

  .profile-status-dot {
    flex: none;
    width: 6.08px;
    height: 6.08px;
    border-radius: 50%;
    background: #34c759;
  }

  .profile-actions {
    display: flex;
    flex-direction: row;
    flex-wrap: wrap;
    align-items: stretch;
    justify-content: flex-end;
    gap: 8.8px;
    min-width: 0;
  }

  .profile-action {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6.4px;
    min-height: 37.6px;
    padding: 8.8px 12.8px;
    border: 1px solid var(--cardBorder);
    border-radius: 10.4px;
    background: transparent;
    color: var(--textBlue);
    font-family: inherit;
    font-size: 13.73px;
    font-weight: 720;
    line-height: 1.2;
    text-decoration: none;
    transition: background-color 0.18s ease, border-color 0.18s ease, transform 0.18s ease;
  }

  .profile-action:hover {
    border-color: var(--ui-accent);
    background: var(--hoverBg);
    transform: translateY(-1px);
  }

  .profile-action.ui-btn--primary {
    border-color: var(--ui-accent);
    background: transparent;
    color: var(--textBlue);
  }

  /* 站内导航：胶囊容器，页签按内容宽度左对齐，选中为短下划线 */
  .about-nav {
    display: flex;
    align-items: center;
    justify-content: flex-start;
    gap: 2px;
    min-height: 52px;
    padding: 6px 10px;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-pill);
    background: var(--cardBg);
    box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
    overflow-x: auto;
    scrollbar-width: none;
  }

  .about-nav::-webkit-scrollbar {
    display: none;
  }

  .about-tab {
    position: relative;
    flex: 0 0 auto;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 7px;
    min-width: max-content;
    min-height: 40px;
    padding: 0 12px;
    border: 0;
    border-radius: var(--radius-pill);
    background: transparent;
    color: var(--maxGreyFont);
    font-family: inherit;
    font-size: var(--text-sm);
    font-weight: 600;
    line-height: var(--leading-sm);
    white-space: nowrap;
    cursor: pointer;
    transition: color 0.18s ease, background-color 0.18s ease;
  }

  .about-tab:hover {
    color: var(--textBlue);
    background: color-mix(in srgb, var(--ui-accent) 8%, transparent);
  }

  /* 选中：淡蓝胶囊底 + 蓝色图标与文字 */
  .about-tab--active {
    color: var(--textBlue);
    background: color-mix(in srgb, var(--ui-accent) 14%, transparent);
  }

  .about-tab--active:hover {
    background: color-mix(in srgb, var(--ui-accent) 18%, transparent);
  }

  .about-tab svg {
    flex: none;
  }

  /* 友链数量：浅蓝胶囊计数 */
  .about-tab-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 22px;
    height: 20px;
    padding: 0 7px;
    border-radius: var(--radius-pill);
    background: color-mix(in srgb, var(--ui-accent) 14%, transparent);
    color: var(--textBlue);
    font-size: 11.5px;
    font-weight: 600;
    line-height: 1;
  }

  /* 朋友圈占位卡片 */
  .moments-card {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 12px;
    min-height: 320px;
    padding: 48px 24px;
    text-align: center;
  }

  .moments-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    height: 56px;
    border-radius: 50%;
    background: color-mix(in srgb, var(--ui-accent) 12%, transparent);
    color: var(--textBlue);
  }

  .moments-title {
    margin: 0;
    color: var(--fontColor);
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
    font-weight: 700;
  }

  .moments-desc {
    margin: 0;
    color: var(--maxGreyFont);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .moments-back {
    margin-top: 4px;
  }

  /* 主列 + 侧列：1fr / minmax(15rem, 18rem) */
  .about-columns {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(240px, 288px);
    gap: var(--ui-page-gap);
    align-items: start;
  }

  .about-col {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    min-width: 0;
  }

  .about-col--main {
    grid-column: 1;
  }

  .about-col--side {
    grid-column: 2;
  }

  .about-col--side .about-card {
    padding: 16px;
  }

  /* README 面板：卡片底板、描边与内边距 */
  .profile-readme {
    position: relative;
    z-index: 1;
    overflow: visible;
    padding: clamp(16px, 2.5vw, 23.2px);
    border: 1px solid color-mix(in srgb, var(--ui-accent) 14%, var(--cardBorder));
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: 0 0.7rem 1.8rem rgba(58, 91, 137, 0.06);
  }

  .profile-panel__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12.8px;
  }

  .profile-panel__title {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .profile-panel__title svg {
    flex: none;
    color: var(--textBlue);
    font-size: 17.28px;
  }

  .profile-panel__title h2 {
    margin: 0;
    color: var(--fontColor);
    font-size: 16px;
    font-weight: 780;
    letter-spacing: -0.015em;
  }

  .profile-panel__meta {
    color: var(--greyFontColor);
    font-size: 10.88px;
    white-space: nowrap;
  }

  .profile-readme__body {
    margin-top: 17.6px;
    padding-top: 16px;
    border-top: 1px solid var(--cardBorder);
  }

  .profile-readme__quote {
    margin: 0 0 18.4px;
    padding: 12.8px 16px;
    border: 1px solid color-mix(in srgb, var(--ui-accent) 18%, var(--cardBorder));
    border-radius: 11.2px;
    background: color-mix(in srgb, var(--ui-accent) 7%, var(--ui-card-bg));
    color: var(--fontColor);
    font-size: clamp(16px, 1.8vw, 18.88px);
    font-weight: 700;
    line-height: 1.7;
  }

  /* Markdown 正文：内容由 v-html 注入，内部标签需要 :deep 才能命中 */
  .profile-markdown {
    margin: 0;
    color: var(--maxGreyFont);
    overflow-wrap: anywhere;
  }

  .profile-markdown :deep(h1) {
    display: none;
  }

  .profile-markdown :deep(p) {
    max-width: none;
    margin: 13.6px 0 0;
    font-size: 14.72px;
    line-height: 1.9;
  }

  .profile-markdown :deep(p:first-of-type) {
    margin-top: 0;
  }

  .profile-markdown :deep(strong) {
    color: color-mix(in srgb, var(--ui-accent) 80%, var(--fontColor));
  }

  .profile-markdown :deep(h2) {
    margin: 23.2px 0 8.8px;
    color: var(--fontColor);
    font-family: "KaiTi", "STKaiti", var(--font-display);
    font-size: 18.56px;
    font-weight: 780;
    letter-spacing: 0.01em;
    line-height: 1.55;
    text-wrap: balance;
  }

  .profile-markdown :deep(h3) {
    margin: 14.4px 0 5.6px;
    color: var(--fontColor);
    font-family: "KaiTi", "STKaiti", var(--font-display);
    font-size: 16px;
    font-weight: 760;
    letter-spacing: 0.01em;
    line-height: 1.55;
  }

  /* 标题锚点：# 图标默认隐藏，悬停标题时出现 */
  .profile-markdown :deep(.anchor) {
    margin: -4px -4px -4px .2ch;
    padding: 4px;
    opacity: 0;
    color: var(--textBlue);
    text-decoration: none;
    user-select: none;
    transition: opacity 0.15s;
  }

  .profile-markdown :deep(.anchor .anchor-icon) {
    margin-inline: .45ch;
  }

  .profile-markdown :deep(h1:hover .anchor),
  .profile-markdown :deep(h2:hover .anchor),
  .profile-markdown :deep(h3:hover .anchor),
  .profile-markdown :deep(h4:hover .anchor),
  .profile-markdown :deep(h5:hover .anchor),
  .profile-markdown :deep(h6:hover .anchor) {
    opacity: 1;
  }

  /* 人名触发词 + 悬浮卡 */
  .profile-markdown :deep(.profile-author-trigger) {
    --profile-popover-accent: #e4cb73;
    --profile-popover-soft: #fff2c2;
    --profile-popover-ink: #816714;
    position: relative;
    display: inline-block;
    padding-inline: .08em;
    border-radius: .18em;
    background: color-mix(in srgb, var(--profile-popover-soft) 58%, transparent);
    color: var(--profile-popover-ink);
    font-weight: 780;
    text-decoration: underline wavy color-mix(in srgb, var(--profile-popover-accent) 90%, transparent);
    text-decoration-thickness: 1.5px;
    text-underline-offset: .22em;
    cursor: help;
  }

  .profile-markdown :deep(.profile-about-wordmark) {
    --profile-popover-accent: #e4a2b5;
    --profile-popover-soft: #ffe7ed;
    --profile-popover-ink: #984b65;
    position: relative;
    display: inline-block;
    padding-inline: .08em;
    border-radius: .18em;
    background: color-mix(in srgb, var(--profile-popover-soft) 58%, transparent);
    color: var(--profile-popover-ink);
    font-size: 1.08em;
    font-weight: 760;
    letter-spacing: .035em;
    text-decoration: underline wavy color-mix(in srgb, var(--profile-popover-accent) 90%, transparent);
    text-decoration-thickness: 1.5px;
    text-underline-offset: .2em;
    cursor: help;
  }

  .profile-markdown :deep(.profile-author-trigger:focus-visible) {
    border-radius: .15rem;
    outline: 2px solid #7654c28c;
    outline-offset: 3px;
  }

  .profile-markdown :deep(.profile-about-wordmark:focus-visible) {
    outline: 2px solid color-mix(in srgb, var(--profile-popover-accent) 65%, transparent);
    outline-offset: 3px;
  }

  .profile-markdown :deep(.profile-author-tooltip) {
    position: absolute;
    z-index: 40;
    top: calc(100% + .38rem);
    left: 0;
    display: flex;
    align-items: center;
    gap: .52rem;
    width: min(16rem, 100vw - 2rem);
    padding: .26rem .68rem;
    border: 1px solid color-mix(in srgb, var(--profile-popover-accent, #8872e8) 30%, var(--cardBorder));
    border-radius: .78rem;
    background: color-mix(in srgb, var(--ui-card-bg) 96%, var(--profile-popover-soft, #8872e8) 4%);
    box-shadow: 0 .45rem 1.2rem color-mix(in srgb, var(--profile-popover-accent, #8872e8) 10%, transparent);
    color: var(--fontColor);
    font-size: .8rem;
    font-weight: 400;
    line-height: 1.45;
    text-decoration: none;
    white-space: normal;
    opacity: 0;
    visibility: hidden;
    transform: translateY(-.25rem);
    transition: opacity .15s, transform .15s, visibility .15s;
    pointer-events: auto;
  }

  .profile-markdown :deep(.profile-author-tooltip::before) {
    position: absolute;
    top: -.3rem;
    left: 1.1rem;
    width: .52rem;
    height: .52rem;
    border-top: 1px solid color-mix(in srgb, var(--profile-popover-accent, #8872e8) 42%, var(--cardBorder));
    border-left: 1px solid color-mix(in srgb, var(--profile-popover-accent, #8872e8) 42%, var(--cardBorder));
    background: color-mix(in srgb, var(--ui-card-bg) 92%, var(--profile-popover-soft, #8872e8) 8%);
    content: "";
    transform: rotate(45deg);
  }

  .profile-markdown :deep(.profile-author-trigger:hover .profile-author-tooltip),
  .profile-markdown :deep(.profile-author-trigger:focus .profile-author-tooltip),
  .profile-markdown :deep(.profile-about-wordmark:hover .profile-author-tooltip),
  .profile-markdown :deep(.profile-about-wordmark:focus .profile-author-tooltip) {
    opacity: 1;
    visibility: visible;
    transform: translateY(0);
  }

  .profile-markdown :deep(.profile-author-tooltip--site) {
    left: 0;
    right: auto;
  }

  .profile-markdown :deep(.profile-author-tooltip--site::before) {
    left: 1.75rem;
    right: auto;
  }

  .profile-markdown :deep(.profile-author-tooltip img) {
    flex: 0 0 2.45rem;
    width: 2.45rem;
    height: 2.45rem;
    border: 2px solid color-mix(in srgb, var(--profile-popover-accent, #8872e8) 45%, var(--ui-card-bg));
    border-radius: 50%;
    object-fit: cover;
  }

  .profile-markdown :deep(.profile-author-tooltip__copy) {
    display: grid;
    gap: .08rem;
    min-width: 0;
  }

  .profile-markdown :deep(.profile-author-tooltip__copy strong) {
    color: var(--profile-popover-ink, var(--fontColor));
    font-size: .9rem;
    font-weight: 780;
  }

  .profile-markdown :deep(.profile-author-tooltip__role) {
    color: color-mix(in srgb, var(--profile-popover-ink, var(--ui-accent)) 90%, var(--fontColor));
    font-size: .72rem;
    font-weight: 650;
  }

  .profile-markdown :deep(.profile-author-tooltip__bio) {
    color: color-mix(in srgb, var(--fontColor) 72%, var(--greyFontColor));
    font-size: .76rem;
    line-height: 1.42;
  }

  /* 高亮词与科技栈标签 */
  .profile-markdown :deep(.profile-about-accent) {
    font-weight: 700;
  }

  .profile-markdown :deep(.profile-about-accent--blue) {
    color: color-mix(in srgb, #287fc3 86%, var(--fontColor));
  }

  .profile-markdown :deep(.profile-about-accent--violet) {
    color: color-mix(in srgb, #875bd1 84%, var(--fontColor));
  }

  .profile-markdown :deep(.profile-about-accent--mint) {
    color: color-mix(in srgb, #128b7d 86%, var(--fontColor));
  }

  .profile-markdown :deep(.profile-tech-pill) {
    display: inline-block;
    margin: 0 .04em;
    padding: .03em .4em;
    border: 1px solid color-mix(in srgb, currentColor 17%, transparent);
    border-radius: .45em;
    font-size: .88em;
    font-weight: 680;
    line-height: 1.55;
    white-space: nowrap;
  }

  .profile-markdown :deep(.profile-tech-pill--astro) {
    color: color-mix(in srgb, #7654c2 86%, var(--fontColor));
    background: color-mix(in srgb, #7654c2 9%, var(--ui-card-bg));
  }

  .profile-markdown :deep(.profile-tech-pill--svelte) {
    color: color-mix(in srgb, #db542f 88%, var(--fontColor));
    background: color-mix(in srgb, #db542f 8%, var(--ui-card-bg));
  }

  .profile-markdown :deep(.profile-tech-pill--typescript) {
    color: color-mix(in srgb, #287fc3 88%, var(--fontColor));
    background: color-mix(in srgb, #287fc3 8%, var(--ui-card-bg));
  }

  .profile-markdown :deep(.profile-tech-pill--tailwind) {
    color: color-mix(in srgb, #128b9f 88%, var(--fontColor));
    background: color-mix(in srgb, #128b9f 8%, var(--ui-card-bg));
  }

  .profile-markdown :deep(.profile-tech-pill--waline) {
    color: color-mix(in srgb, #168768 88%, var(--fontColor));
    background: color-mix(in srgb, #168768 8%, var(--ui-card-bg));
  }

  .profile-markdown :deep(.profile-tech-pill--umami) {
    color: color-mix(in srgb, #bd6a20 88%, var(--fontColor));
    background: color-mix(in srgb, #bd6a20 8%, var(--ui-card-bg));
  }

  /* 卡片标题：标题下一条分隔线 */
  .about-card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12.8px;
    padding-bottom: 12px;
    border-bottom: 1px solid var(--cardBorder);
  }

  .about-head-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex: none;
    width: auto;
    height: auto;
    border-radius: 0;
    background: none;
    color: var(--textBlue);
  }

  .about-head-icon svg {
    width: 17.28px;
    height: 17.28px;
  }

  .about-card-title {
    font-size: 17.6px;
    font-weight: 780;
    letter-spacing: -0.015em;
    line-height: 1.3;
    color: var(--fontColor);
  }

  /* 关注领域 */
  .focus-group + .focus-group {
    margin-top: 13.6px;
  }

  /* 正在关注：简介段落排版 */
  .interest-desc {
    margin: 0 0 2px;
    font-size: 12.67px;
    line-height: 1.75;
    color: var(--maxGreyFont);
  }

  .focus-label {
    font-size: 11.44px;
    font-weight: 720;
    letter-spacing: 0.08em;
    color: var(--greyFontColor);
  }

  .chip-row {
    display: flex;
    flex-wrap: wrap;
    gap: 5.6px;
    margin-top: 7.2px;
  }

  .chip {
    display: inline-flex;
    align-items: center;
    gap: 4.8px;
    padding: 4.48px 8px;
    border: 1px solid var(--cardBorder);
    border-color: color-mix(in srgb, var(--ui-accent) 16%, var(--cardBorder));
    border-radius: 7.2px;
    background: color-mix(in srgb, var(--ui-accent) 6%, transparent);
    color: var(--maxGreyFont);
    font-family: inherit;
    font-size: 11.44px;
    line-height: 1.4;
    cursor: pointer;
    transition: border-color 0.18s ease, color 0.18s ease;
  }

  .chip:hover {
    border-color: var(--ui-accent);
    color: var(--textBlue);
  }

  /* 技术轨迹：底部备注 */
  .tech-note {
    margin: 10px 0 0;
    font-size: 12.67px;
    line-height: 1.7;
    color: var(--greyFontColor);
  }

  .chip--static {
    cursor: default;
  }

  .chip--static:hover {
    border-color: color-mix(in srgb, var(--ui-accent) 16%, var(--cardBorder));
    color: var(--maxGreyFont);
  }

  /* 服务器状态 */
  .server-state {
    display: inline-flex;
    align-items: center;
    gap: 4.8px;
    margin-left: auto;
    font-size: 11.62px;
    font-weight: 720;
    line-height: 1.4;
    white-space: nowrap;
    color: var(--maxGreyFont);
  }

  .server-dot {
    flex: none;
    width: 6.72px;
    height: 6.72px;
    border-radius: 50%;
    background: var(--greyFontColor);
    box-shadow: 0 0 0 3.2px rgba(120, 120, 120, 0.14);
  }

  .server-dot--online {
    background: #34c759;
    box-shadow: 0 0 0 3.2px rgba(52, 199, 89, 0.14);
  }

  .server-dot--offline {
    background: #e19a45;
    box-shadow: 0 0 0 3.2px rgba(225, 154, 69, 0.16);
  }

  .server-state-text {
    color: var(--fontColor);
  }

  .server-metric-list {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 6.4px;
    margin: 12.8px 0 0;
    padding: 0;
    list-style: none;
  }

  /* 每行：左侧图标 + 标题/副标题 + 右侧百分比 + 下方进度条 */
  .server-metric {
    display: flex;
    align-items: flex-start;
    gap: 8.8px;
    min-width: 0;
    padding: 9px 9.6px;
    border: 1px solid color-mix(in srgb, var(--ui-accent) 12%, var(--cardBorder));
    border-radius: 9.6px;
    background: color-mix(in srgb, var(--ui-accent) 4%, transparent);
  }

  .server-metric-icon {
    flex: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 25.6px;
    height: 25.6px;
    border-radius: var(--radius-sm);
    color: var(--textBlue);
    background: color-mix(in srgb, var(--ui-accent) 12%, transparent);
  }

  .server-metric-body {
    flex: 1;
    min-width: 0;
  }

  .server-metric-top {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 8px;
  }

  .server-metric-text {
    min-width: 0;
  }

  .server-metric-title {
    font-size: 12.16px;
    font-weight: 760;
    line-height: 1.35;
    color: var(--fontColor);
  }

  .server-metric-sub {
    margin-top: 1.6px;
    font-size: 10.75px;
    line-height: 1.4;
    color: var(--greyFontColor);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .server-metric-percent {
    flex: none;
    font-size: 12.67px;
    font-weight: 780;
    font-variant-numeric: tabular-nums;
    color: var(--fontColor);
  }

  .server-metric-bar {
    height: 3.6px;
    margin-top: 6.4px;
    border-radius: var(--radius-pill);
    background: color-mix(in srgb, var(--fontColor) 8%, transparent);
    overflow: hidden;
  }

  .server-metric-bar span {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: linear-gradient(90deg,
      color-mix(in srgb, var(--ui-accent) 72%, #fff),
      var(--ui-accent));
    transition: width .45s ease;
  }

  /* 系统这一行没有使用率，不需要进度条 */
  .server-metric--plain {
    align-items: center;
  }

  .server-metric--plain .server-metric-sub {
    white-space: normal;
    overflow-wrap: anywhere;
  }

  .server-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px 8px;
    margin-top: 11.2px;
    font-size: 10.91px;
    line-height: 1.5;
    color: var(--greyFontColor);
  }

  /* 魔改日记时间线 */
  .timeline {
    display: grid;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .timeline li {
    position: relative;
    padding: 0 0 12px 18.4px;
  }

  .timeline li:last-child {
    padding-bottom: 0;
  }

  .timeline li::before {
    content: "";
    position: absolute;
    top: 4px;
    left: 0;
    box-sizing: border-box;
    width: 8.32px;
    height: 8.32px;
    border: 2px solid var(--cardBg);
    border-radius: 50%;
    background: var(--ui-accent);
    box-shadow: 0 0 0 1px color-mix(in srgb, var(--ui-accent) 34%, transparent);
  }

  .timeline li:not(:last-child)::after {
    content: "";
    position: absolute;
    top: 14px;
    bottom: 2px;
    left: 3.68px;
    width: 1px;
    background: color-mix(in srgb, var(--ui-accent) 30%, var(--cardBorder));
  }

  .timeline-date {
    font-size: 10.91px;
    font-weight: 730;
    line-height: 1.5;
    color: var(--textBlue);
  }

  .timeline-title {
    margin-top: 1.6px;
    font-size: 12.67px;
    font-weight: 720;
    line-height: 1.45;
    color: var(--fontColor);
    overflow-wrap: anywhere;
  }

  .timeline-desc {
    margin: 2.4px 0 0;
    font-size: 11.62px;
    line-height: 1.55;
    color: var(--maxGreyFont);
    overflow-wrap: anywhere;
  }

  /* 开源致谢 */
  .credit-list {
    display: grid;
    gap: 8px;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .credit-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8.8px 9.6px;
    border: 1px solid var(--cardBorder);
    border-radius: 8.8px;
    color: inherit;
    text-decoration: none;
    transition: background-color 0.18s ease, border-color 0.18s ease;
  }

  .credit-item:hover {
    border-color: var(--ui-accent);
    background: var(--hoverBg);
  }

  .credit-main {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
  }

  .credit-name {
    font-size: 13.02px;
    font-weight: 720;
    line-height: 1.4;
    color: var(--fontColor);
  }

  .credit-desc {
    font-size: 10.91px;
    line-height: 1.5;
    color: var(--greyFontColor);
    overflow-wrap: anywhere;
  }

  .credit-arrow {
    flex: none;
    margin-left: auto;
    color: var(--greyFontColor);
  }

  .credit-item:hover .credit-arrow {
    color: var(--textBlue);
  }

  /* 联系方式 */
  .contact-list {
    display: grid;
    gap: 5.6px;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .contact-item {
    display: grid;
    grid-template-columns: 17.6px minmax(0, 1fr) auto;
    align-items: center;
    gap: 7.2px;
    padding: 7.52px 7.2px;
    border-radius: 7.2px;
    color: inherit;
    text-decoration: none;
    transition: background-color 0.18s ease;
  }

  .contact-item:hover {
    background: color-mix(in srgb, var(--ui-accent) 8%, transparent);
  }

  .contact-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 17.6px;
    height: 17.6px;
    color: var(--maxGreyFont);
  }

  .contact-item:hover .contact-icon {
    color: var(--textBlue);
  }

  .contact-label {
    font-size: 13.02px;
    font-weight: 680;
    color: var(--fontColor);
  }

  .contact-value {
    overflow: hidden;
    font-size: 10.91px;
    text-align: right;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: var(--greyFontColor);
  }

  .more-link {
    display: inline-flex;
    align-items: center;
    gap: 3.2px;
    padding: 0;
    border: 0;
    background: none;
    color: var(--textBlue);
    font-family: inherit;
    font-size: 12.32px;
    font-weight: 680;
    line-height: 1.4;
    white-space: nowrap;
    cursor: pointer;
  }

  .more-link:hover {
    opacity: 0.78;
  }

  /* 项目卡片标签 */  .about-empty {
    margin: 0;
    padding: 4px 0;
    font-size: 12.67px;
    line-height: 1.7;
    color: var(--greyFontColor);
  }

  /* ===== 本人项目 ===== */
  .projects-head {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 14.4px;
  }

  .projects-kicker {
    margin: 0 0 2px;
    font-size: 10.91px;
    font-weight: 760;
    letter-spacing: 0.16em;
    color: var(--greyFontColor);
  }

  .projects-title {
    margin: 0;
    font-size: 20.42px;
    font-weight: 780;
    line-height: 1.4;
    color: var(--fontColor);
  }

  .projects-note {
    flex: none;
    font-size: 11.44px;
    color: var(--greyFontColor);
  }

  .project-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 11.2px;
  }

  .project-card {
    display: flex;
    align-items: flex-start;
    gap: 10.4px;
    padding: 13.12px;
    border: 1px solid var(--cardBorder);
    border-radius: 12.48px;
    color: inherit;
    text-decoration: none;
    transition: transform 0.18s ease, border-color 0.18s ease, background-color 0.18s ease;
  }

  .project-card:hover {
    border-color: var(--ui-accent);
    background: var(--hoverBg);
    transform: translateY(-2px);
  }

  .project-icon {
    flex: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    border-radius: 9px;
    background: var(--subtleBg);
    color: var(--maxGreyFont);
  }

  .project-card--blue .project-icon {
    color: #3b82f6;
  }

  .project-card--mint .project-icon {
    color: #14b8a6;
  }

  .project-card--gold .project-icon {
    color: #d9a520;
  }

  .project-card--violet .project-icon {
    color: #8b5cf6;
  }

  .project-body {
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;
  }

  .project-title-text {
    font-size: 14.08px;
    font-weight: 760;
    line-height: 1.45;
    color: var(--fontColor);
    overflow-wrap: anywhere;
  }

  .project-desc {
    font-size: 11.62px;
    line-height: 1.6;
    color: var(--maxGreyFont);
    overflow-wrap: anywhere;
  }

  .project-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 4.8px;
  }

  .project-tags em {
    padding: 1.6px 6.4px;
    border-radius: var(--radius-pill);
    background: var(--subtleBg);
    font-size: 10.5px;
    font-style: normal;
    line-height: 1.6;
    color: var(--greyFont);
  }

  .projects-more {
    margin: 12.8px 0 0;
    font-size: 11.9px;
    line-height: 1.7;
    color: var(--greyFontColor);
  }

  /* ===== 收尾卡 ===== */
  .profile-footer {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .profile-footer-eyebrow {
    font-size: 11.26px;
    font-weight: 780;
    letter-spacing: 0.12em;
    color: var(--textBlue);
  }

  .profile-footer-text {
    margin: 0;
    min-width: 0;
    font-size: 14.96px;
    line-height: 1.7;
    color: var(--maxGreyFont);
    overflow-wrap: anywhere;
    /* 窄屏与按钮同行时让两行字数更均衡，避免最后一个词单独成行 */
    text-wrap: balance;
  }

  .profile-footer-row {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    width: 100%;
  }

  .profile-footer-link {
    flex: none;
    margin: 0;
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--textBlue);
    font: inherit;
    font-size: 13.73px;
    font-weight: 720;
    line-height: 1.7;
    white-space: nowrap;
    cursor: pointer;
  }

  .profile-footer-link:hover {
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  /* ===== 右栏 ===== */
  .rail-kicker {
    font-size: 11.26px;
    font-weight: 780;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    color: var(--greyFontColor);
  }

  .rail-clock {
    margin-top: 6px;
    font-size: 31.68px;
    font-weight: 800;
    letter-spacing: -0.03em;
    line-height: 1.1;
    font-variant-numeric: tabular-nums;
    color: var(--fontColor);
  }

  .rail-greeting {
    margin-top: 2px;
    font-size: 14.96px;
    color: var(--maxGreyFont);
  }

  .rail-date {
    margin-top: 6px;
    font-size: 11.97px;
    color: var(--greyFontColor);
  }

  .rail-stat-list {
    display: grid;
    gap: 5.6px;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .rail-stat {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 8px;
    padding: 8px 7.2px;
    border: 1px solid var(--cardBorder);
    border-radius: 8.8px;
  }

  .rail-stat-label {
    flex: none;
    font-size: 10.91px;
    color: var(--greyFontColor);
  }

  .rail-stat-value {
    min-width: 0;
    font-size: 12.67px;
    font-weight: 780;
    text-align: right;
    font-variant-numeric: tabular-nums;
    color: var(--fontColor);
    overflow-wrap: anywhere;
  }

  .progress-list {
    display: grid;
    gap: 10px;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .progress-head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 8px;
    font-size: 11.44px;
  }

  .progress-label {
    font-weight: 680;
    color: var(--fontColor);
  }

  .progress-value {
    color: var(--greyFontColor);
  }

  .progress-track {
    height: 5px;
    margin-top: 5px;
    border-radius: var(--radius-pill);
    background: var(--subtleBg);
    overflow: hidden;
  }

  .progress-fill {
    height: 100%;
    border-radius: var(--radius-pill);
    background: var(--ui-accent);
    transition: width 0.4s ease;
  }

  /* 收拢断点：1000 / 900 / 640 */
  @media (max-width: 1000px) {
    .about-container {
      grid-template-columns: minmax(0, 1fr);
    }

    .about-aside {
      order: 2;
    }

    .about-main {
      order: 1;
    }
  }

  @media (max-width: 900px) {
    .about-profile {
      grid-template-columns: auto minmax(0, 1fr);
      gap: 24px 18.4px;
    }

    .profile-actions {
      grid-column: 1 / -1;
      flex-direction: row;
      width: 100%;
      min-width: 0;
    }

    .profile-action {
      flex: 1 1 0;
    }

    .about-columns {
      grid-template-columns: minmax(0, 1fr);
    }

    /* 单列后必须清掉左右列定位，否则 grid-column: 2 会生成隐式列把主列挤成 0 宽 */
    .about-col--main,
    .about-col--side {
      grid-column: 1;
    }

    .about-col--side {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .about-col--side > .about-card:last-child {
      grid-column: 1 / -1;
    }
  }

  @media (max-width: 767px) {
    .about-container {
      width: var(--ui-page-inline);
      max-width: var(--ui-page-width);
      padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    }

    .about-main {
      gap: var(--ui-page-gap);
    }

    .about-card,
    .about-col--side .about-card {
      padding: 18px 16px;
      border-radius: var(--ui-card-radius);
    }

    .about-profile {
      gap: 14px 11.9px;
      padding: 18px 16px;
    }

    .profile-avatar {
      width: 70px;
      height: 70px;
    }

    .profile-kicker {
      gap: 5.2px;
      font-size: 8.62px;
      letter-spacing: 0.08em;
    }

    .profile-kicker-dot {
      width: 6.72px;
      height: 6.72px;
      box-shadow: 0 0 0 2.8px rgba(52, 199, 89, 0.14);
    }

    .profile-kicker-sep,
    .profile-kicker-host {
      display: none;
    }

    .profile-name {
      margin-top: 5.6px;
      font-size: 23.87px;
    }

    .profile-subtitle {
      font-size: 12.01px;
    }

    .profile-tagline {
      margin-top: 8.4px;
      font-size: 12.94px;
      line-height: 1.65;
    }

    .profile-status {
      margin-top: 8.4px;
      font-size: 10.47px;
    }

    .profile-actions {
      gap: 6.3px;
    }

    .profile-action {
      min-height: 30.8px;
      padding: 7px 7.7px;
      border-radius: 9.1px;
      font-size: 11.09px;
    }

    .about-nav {
      min-height: 44px;
      padding: 0 6px;
    }

    .about-tab {
      gap: 5px;
      padding: 0 9px;
      font-size: var(--text-xs);
      line-height: var(--leading-xs);
    }

    .about-tab--active::after {
      right: 9px;
      left: 9px;
    }

    .about-tab-count {
      min-width: 19px;
      height: 17px;
      padding: 0 5px;
      font-size: 10px;
    }

    .moments-card {
      min-height: 240px;
      padding: 32px 16px;
    }

    .moments-title {
      font-size: var(--text-md);
      line-height: var(--leading-md);
    }

    .moments-desc {
      font-size: var(--text-xs);
      line-height: var(--leading-xs);
    }

    .about-columns,
    .about-col,
    .about-col--side {
      grid-template-columns: minmax(0, 1fr);
    }

    .about-card-title {
      font-size: 15.84px;
    }

    .profile-readme {
      padding: 14.4px;
      border-radius: 15.2px;
    }

    .profile-panel__meta {
      font-size: 9.92px;
    }

    .profile-readme__quote {
      padding: 11.2px 12.8px;
      font-size: 14.72px;
    }

    .profile-markdown :deep(p) {
      font-size: 13.76px;
      line-height: 1.8;
    }

    .profile-markdown :deep(h2) {
      font-size: 17.28px;
    }

    .chip {
      font-size: 11.09px;
    }

    .project-grid {
      grid-template-columns: minmax(0, 1fr);
      gap: 8.12px;
    }

    .project-card {
      padding: 10.08px;
      border-radius: 10.1px;
    }

    .server-meta {
      font-size: 10.56px;
    }

    .timeline-title {
      font-size: 12.32px;
    }

    .timeline-desc {
      font-size: 11.09px;
    }
  }
</style>
